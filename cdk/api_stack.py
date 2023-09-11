import os

import aws_cdk.aws_ec2 as ec2
import aws_cdk.aws_ecs as ecs
import aws_cdk.aws_ecs_patterns as ecs_patterns
from aws_cdk import (Duration, RemovalPolicy, Stack,
                     aws_applicationautoscaling, aws_ec2, aws_ecr_assets,
                     aws_ecs, aws_ecs_patterns, aws_efs,
                     aws_elasticloadbalancingv2, aws_iam, aws_logs, aws_qldb,
                     aws_rds, aws_route53, aws_s3, aws_secretsmanager, aws_sns,
                     aws_sqs)
from aws_cdk.aws_logs import RetentionDays
from constructs import Construct


class MakeStacks(Stack):
    def __init__(self, scope: Construct, construct_id: str, **kwargs) -> None:
        super().__init__(scope, construct_id, **kwargs)

        self.security_groups = []
        self.port = 80
        self.service_name = "api-service"

        # (i) Create VPC
        self.vpc = ec2.Vpc(self, "vpc-production", max_azs=3)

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

        self.security_groups.append(self.security_group)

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

        db_credentials = aws_rds.Credentials.from_generated_secret(username="guardy")

        self.guardy_db = aws_rds.DatabaseInstance(
            scope=self,
            id="db-production",
            credentials=db_credentials,
            engine=aws_rds.DatabaseInstanceEngine.postgres(
                version=aws_rds.PostgresEngineVersion.VER_11_16(),
            ),
            allocated_storage=10,
            database_name="guardy",
            instance_type=aws_ec2.InstanceType.of(
                instance_class=aws_ec2.InstanceClass.BURSTABLE3,
                instance_size=aws_ec2.InstanceSize.MICRO,
            ),
            vpc=self.vpc,
            backup_retention=Duration.days(1),
            iam_authentication=True,
            instance_identifier="db-production",
            security_groups=self.security_groups,
            multi_az=True,
        )

        # (ii) Create Fargate Cluster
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

        # self.service_task_definition.add_to_execution_role_policy(
        #    aws_iam.PolicyStatement(
        #        actions=["ecs:AdministratorAccess"],
        #        resources=["*"],
        #    )
        # )

        # this is the main service container, no cpu limit
        self.container_definition = self.service_task_definition.add_container(
            id=f"{self.service_name}-container-production",
            container_name=self.service_name,
            image=self.image,
            port_mappings=self.port_mappings,
            # command=["./api_entrypoint.sh"],
            health_check=api_health_check,
            environment={
                "DB_USERNAME": "admin",
                "DB_PASSWORD": "admin",
                "DB_HOST": "localhost",
                "DB_PORT": "5432",
                "DB_NAME": "postgres",
                "environment": "production",
                "SSL_SECRET_KEY": "d1e48901fb8572f861a16be36a40bc9d135b94c4e57415e374087db11d907ff7",
                "SSL_ALGORITHM": "AES256",
                "AWS_DEFAULT_REGION": "us-east-2",
                "AWS_ACCESS_KEY_ID": "access_key",
                "AWS_SECRET_ACCESS_KEY": "secret_key",
            },
            logging=aws_ecs.LogDrivers.aws_logs(
                stream_prefix="my-log-group", log_retention=RetentionDays.THREE_DAYS
            ),
            essential=True,
        )

        # (iii) Define Docker image for the Service
        # image = ecs_patterns.ApplicationLoadBalancedTaskImageOptions(
        #    image=ecs.ContainerImage.from_asset(
        #        directory="../src",
        #    )
        # )

        # (iv) Create Fargate Service and ALB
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
