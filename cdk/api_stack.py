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

        self.port = 80
        self.service_name = "api-service"

        # (i) Create VPC
        self.vpc = ec2.Vpc(self, "vpc-production", max_azs=3)

        self.vpc.add_interface_endpoint(
            id="secretsmanager-vpc-endpoint",
            service=aws_ec2.InterfaceVpcEndpointAwsService.SECRETS_MANAGER,
        )
        self.security_group = aws_ec2.SecurityGroup(
            scope=self,
            id=f"{self.service_name}-sg-production",
            security_group_name=f"{self.service_name}-sg-production",
            vpc=self.vpc,
            allow_all_outbound=True,
            description=f"Api service security group",
        )

        security_groups = [self.security_group]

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
            backup_retention=Duration.days(0),
            iam_authentication=True,
            instance_identifier="guardy-db-production",
            security_groups=security_groups,
            multi_az=False,
            publicly_accessible=True,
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
            security_groups=security_groups,
            iam_auth=False,
        )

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
            exclude=["*.pyc", ".venv"],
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

        self.service_task_definition.task_role.add_to_principal_policy(
            aws_iam.PolicyStatement(
                effect=aws_iam.Effect.ALLOW,
                actions=["secretsmanager:GetSecretValue"],
                resources=[self.db_secret.secret_arn],
            )
        )

        # this is the main service container, no cpu limit
        self.environment_variables: Dict[str, str] = {
            "environment": "production",
            "SSL_SECRET_KEY": "d1e48901fb8572f861a16be36a40bc9d135b94c4e57415e374087db11d907ff7",
            "SSL_ALGORITHM": "HS256",
            "db_secret_id": self.db_secret.secret_arn,
            "db_endpoint": self.guardy_db_proxy.endpoint,
        }

        self.container_definition = self.service_task_definition.add_container(
            id=f"{self.service_name}-container-production",
            container_name=self.service_name,
            image=self.image,
            environment=self.environment_variables,
            port_mappings=[
                aws_ecs.PortMapping(
                    container_port=self.port,
                    protocol=aws_ecs.Protocol.TCP,
                ),
            ],
            logging=aws_ecs.LogDrivers.aws_logs(
                stream_prefix="my-log-group", log_retention=RetentionDays.THREE_DAYS
            ),
            essential=True,
        )

        self.ecs_service = ecs_patterns.ApplicationLoadBalancedFargateService(
            self,
            self.service_name,
            cluster=self.ecs_cluster,
            cpu=256,
            memory_limit_mib=512,
            desired_count=1,
            task_definition=self.service_task_definition,
            security_groups=security_groups,
            protocol=aws_elasticloadbalancingv2.ApplicationProtocol.HTTP,
        )

        lambda_task_name = f"alarm-trigger-lambda-task-production"

        lambda_function = aws_lambda.DockerImageFunction(
            self,
            id=lambda_task_name,
            function_name=lambda_task_name,
            code=aws_lambda.DockerImageCode.from_image_asset(
                "../src", exclude=["*.pyc", ".venv"]
            ),
            vpc=self.vpc,
            security_groups=security_groups,
            environment=self.environment_variables,
        )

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
