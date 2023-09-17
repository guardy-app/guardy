import os
from typing import Dict

import aws_cdk.aws_ec2 as ec2
import aws_cdk.aws_ecs as ecs
import aws_cdk.aws_ecs_patterns as ecs_patterns
from aws_cdk import (Duration, Stack, aws_ec2, aws_ecr_assets, aws_ecs,
                     aws_elasticloadbalancingv2, aws_events,
                     aws_events_targets, aws_iam, aws_lambda, aws_rds)
from aws_cdk.aws_logs import RetentionDays
from constructs import Construct


class MakeStacks(Stack):
    def __init__(self, scope: Construct, construct_id: str, **kwargs) -> None:
        super().__init__(scope, construct_id, **kwargs)
        self.environment_variables: Dict[str, str] = {
            "environment": "production",
            "SSL_SECRET_KEY": "d1e48901fb8572f861a16be36a40bc9d135b94c4e57415e374087db11d907ff7",
            "SSL_ALGORITHM": "AES256",
        }

        self.security_groups = []
        self.port = 80
        self.service_name = "api-service"

        # (i) Create VPC
        self.vpc = ec2.Vpc(self, "vpc-production", max_azs=3)

        self.vpc.add_interface_endpoint(
            id="secretsmanager-vpc-endpoint",
            service=aws_ec2.InterfaceVpcEndpointAwsService.SECRETS_MANAGER,
        )

        db_security_group = aws_ec2.SecurityGroup(
            scope=self,
            id="guardy-db-sg",
            description="guardy-db-production/guardy-db-sg-production",
            vpc=self.vpc,
        )
        self.connect_to_db_security_group = aws_ec2.SecurityGroup(
            scope=self,
            id="connect-to-guardy-db-sg",
            vpc=self.vpc,
            description="guardy-db-production/connect-to-guardy-db-sg-production",
            allow_all_outbound=False,
        )
        db_security_group.add_ingress_rule(
            peer=self.connect_to_db_security_group,
            connection=aws_ec2.Port.tcp(5432),
            description="Allow connection to this guardy db from ec2",
        )
        self.connect_to_db_security_group.add_egress_rule(
            peer=db_security_group,
            connection=aws_ec2.Port.tcp(5432),
            description="Allow connection from this ec2 to guardy db",
        )

        self.guardy_db = aws_rds.DatabaseInstance(
            scope=self,
            id="guardy-db-production",
            credentials=aws_rds.Credentials.from_generated_secret(username="guardy"),
            engine=aws_rds.DatabaseInstanceEngine.postgres(
                version=aws_rds.PostgresEngineVersion.VER_11_16,
            ),
            allocated_storage=20,
            database_name="guardy",
            instance_type=aws_ec2.InstanceType.of(
                instance_class=aws_ec2.InstanceClass.BURSTABLE3,
                instance_size=aws_ec2.InstanceSize.MICRO,
            ),
            vpc=self.vpc,
            backup_retention=Duration.days(1),
            iam_authentication=True,
            instance_identifier="guardy-db-production",
            security_groups=[db_security_group],
            multi_az=True,
        )

        proxy_target = aws_rds.ProxyTarget.from_instance(self.guardy_db)
        self.db_secret = self.guardy_db.secret
        proxy_secrets = [self.db_secret]

        self.guardy_db_proxy = aws_rds.DatabaseProxy(
            self,
            id="guardy-db-proxy",
            db_proxy_name="guardy-db-proxy",
            proxy_target=proxy_target,
            secrets=proxy_secrets,
            vpc=self.vpc,
            vpc_subnets=aws_ec2.SubnetSelection(
                subnet_type=aws_ec2.SubnetType.PRIVATE_WITH_EGRESS,
            ),
            security_groups=[self.connect_to_db_security_group],
            iam_auth=False,
        )

        self.security_group = aws_ec2.SecurityGroup(
            scope=self,
            id=f"{self.service_name}-sg-production",
            security_group_name=f"{self.service_name}-sg-production",
            vpc=self.vpc,
            allow_all_outbound=True,
            description=f"Api service security group",
        )

        self.security_group.add_ingress_rule(
            peer=aws_ec2.Peer.ipv4(cidr_ip=self.vpc.vpc_cidr_block),
            connection=aws_ec2.Port.tcp(self.port),
            description=f"Allow vpc to the {self.service_name} port {self.port}",
        )

        self.security_group.add_ingress_rule(
            aws_ec2.Peer.any_ipv4(),
            ec2.Port.tcp(22),
            "allow SSH connections from anywhere",
        )
        self.security_group.connections.allow_to(
            other=self.guardy_db_proxy,
            port_range=aws_ec2.Port.tcp(5432),
            description="Allow access to RDS Proxy",
        )

        self.security_groups.append(self.security_group)

        # (ii) Create Fargate Cluster
        api_health_check = aws_ecs.HealthCheck(
            retries=3,
            command=["CMD-SHELL", "exit 0"],
            timeout=Duration.seconds(15),
            interval=Duration.seconds(30),
            start_period=Duration.seconds(60),
        )

        self.port_mappings = [
            aws_ecs.PortMapping(
                container_port=self.port,
                protocol=aws_ecs.Protocol.TCP,
            ),
        ]

        self.ecs_cluster = ecs.Cluster(
            self,
            "cluster-production",
            vpc=self.vpc,
        )

        self.docker_image = aws_ecr_assets.DockerImageAsset(
            scope=self,
            id=f"{self.service_name}-docker-image-production",
            directory=os.path.join(
                os.path.dirname(os.path.realpath(__file__)),
                "../src",
            ),
            file="Dockerfile.api",
        )
        self.image = aws_ecs.ContainerImage.from_docker_image_asset(
            asset=self.docker_image
        )

        self.service_task_definition = aws_ecs.FargateTaskDefinition(
            scope=self,
            id="api-task-definition-production",
            cpu=256,
            memory_limit_mib=512,
            family=f"{self.service_name}-family-production",
        )

        self.grant_secret_access(
            secret_arn=self.db_secret.secret_arn,
            secret_env_name="db_secret_id",
            additional_envs={"db_endpoint": self.guardy_db_proxy.endpoint},
        )

        # this is the main service container, no cpu limit
        self.container_definition = self.service_task_definition.add_container(
            id=f"{self.service_name}-container-production",
            container_name=self.service_name,
            image=self.image,
            port_mappings=self.port_mappings,
            health_check=api_health_check,
            logging=aws_ecs.LogDrivers.aws_logs(
                stream_prefix="my-log-group", log_retention=RetentionDays.THREE_DAYS
            ),
            essential=True,
        )
        for var in self.environment_variables:
            self.container_definition.add_environment(
                name=var,
                value=self.environment_variables[var],
            )

        self.ecs_service = ecs_patterns.ApplicationLoadBalancedFargateService(
            self,
            self.service_name,
            cluster=self.ecs_cluster,
            cpu=256,
            memory_limit_mib=512,
            desired_count=2,
            task_definition=self.service_task_definition,
            protocol=aws_elasticloadbalancingv2.ApplicationProtocol.HTTP,
        )

        self.ecs_service.service._configure_aws_vpc_networking_with_security_groups(
            vpc=self.vpc,
            assign_public_ip=False,
            security_groups=self.security_groups,
        )

        lambda_task_name = f"alarm-trigger-lambda-task-production"

        self.lambda_env: Dict[str, str] = {
            "ENV": "PROD",
            "ENVIRONMENT": "production",
            "DD_FLUSH_TO_LOG": "true",
            "DD_TRACE_ENABLED": "true",
            "DD_LAMBDA_HANDLER": "tasks.trigger_alarms.handler",
            "DD_TRACE_MANAGED_SERVICES": "true",
            "DD_ENV": "prod",
            "DD_SERVICE": lambda_task_name,
            "DD_VERSION": "1.0.0",
        }

        lambda_function_construct = aws_lambda.DockerImageFunction(
            scope=self,
            id=lambda_task_name,
            code=aws_lambda.DockerImageCode.from_image_asset(
                directory=os.path.join(
                    os.path.dirname(os.path.realpath(__file__)), "../src"
                ),
                platform=aws_ecr_assets.Platform.LINUX_ARM64,
            ),
            environment=self.environment_variables | self.lambda_env,
            architecture=aws_lambda.Architecture.ARM_64,
            function_name=lambda_task_name,
            vpc=self.vpc,
            security_groups=self.security_groups,
            timeout=Duration.seconds(10),
            memory_size=256,
            tracing=aws_lambda.Tracing.ACTIVE,
        )
        lambda_function = lambda_function_construct.current_version.lambda_
        lambda_function.add_to_role_policy(
            aws_iam.PolicyStatement(
                effect=aws_iam.Effect.ALLOW,
                actions=[
                    "secretsmanager:GetSecretValue",
                ],
                resources=[self.db_secret.secret_arn],
            )
        )

        aws_events.Rule(
            self,
            id="trigger-alarms",
            rule_name="trigger-alarms-rule-production",
            schedule=aws_events.Schedule.cron(minute="0/1"),  # run every 5 mins
            targets=[aws_events_targets.LambdaFunction(lambda_function)],
        )

    def grant_secret_access(
        self,
        secret_arn: str,
        secret_env_name: str,
        additional_envs: Dict[str, str] = {},
    ) -> None:
        self.environment_variables[secret_env_name] = secret_arn
        for env in additional_envs:
            self.environment_variables[env] = additional_envs[env]
        self.service_task_definition.task_role.add_to_principal_policy(
            aws_iam.PolicyStatement(
                effect=aws_iam.Effect.ALLOW,
                actions=["secretsmanager:GetSecretValue"],
                resources=[secret_arn],
            )
        )
