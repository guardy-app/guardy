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
from constructs import Construct

HTTPS_PORT = 443


class MakeStacks(Stack):
    def __init__(self, scope: Construct, construct_id: str, **kwargs) -> None:
        super().__init__(scope, construct_id, **kwargs)

        self.security_groups = []
        self.port = 80

        # (i) Create VPC
        self.vpc = ec2.Vpc(self, "vpc-production", max_azs=3)

        # (ii) Create Fargate Cluster
        self.ecs_cluster = ecs.Cluster(
            self,
            "cluster-production",
            vpc=self.vpc,
        )

        self.docker_image = aws_ecr_assets.DockerImageAsset(
            scope=self.base_stack,
            id="api-docker-image-production",
            directory=os.path.join(
                os.path.dirname(os.path.realpath(__file__)),
                "../src",
            ),
            file="Dockerfile.api",
        )
        self.image = aws_ecs.ContainerImage.from_docker_image_asset(
            asset=self.docker_image
        )

        self.security_group = aws_ec2.SecurityGroup(
            scope=self,
            id="api-service-sg-production",
            security_group_name=f"api-service-sg-production",
            vpc=self.vpc,
            allow_all_outbound=True,
            description=f"Api service security group",
        )
        self.security_groups.append(self.security_group)

        self.security_group.add_ingress_rule(
            peer=aws_ec2.Peer.ipv4(cidr_ip=self.vpc.vpc_cidr_block),
            connection=aws_ec2.Port.tcp(self.port),
            description=f"Allow vpc to the {self.service_name} port {self.port}",
        )

        self.port_mappings = [
            aws_ecs.PortMapping(
                container_port=self.port,
                protocol=aws_ecs.Protocol.TCP,
            ),
        ]

        self.service_task_definition = aws_ecs.FargateTaskDefinition(
            scope=self,
            id="api-task-definition-production",
            cpu=256,
            memory_limit_mib=512,
            runtime_platform=aws_ecs.RuntimePlatform(
                cpu_architecture=aws_ecs.CpuArchitecture.ARM64,
                operating_system_family=aws_ecs.OperatingSystemFamily.LINUX,
            ),
            family="api-service-family-production",
        )

        api_health_check = aws_ecs.HealthCheck(
            retries=3,
            command=["CMD-SHELL", "exit 0"],
            timeout=Duration.seconds(15),
            interval=Duration.seconds(30),
            start_period=Duration.seconds(60),
        )

        # this is the main service container, no cpu limit
        self.container_definition = self.service_task_definition.add_container(
            id="api-service-container-production",
            container_name="api-service",
            image=self.image,
            # memory reservation only required in ec2 task. does not apply to fargate
            linux_parameters=aws_ecs.LinuxParameters(
                scope=self,
                id="api-service-container-linux-parameters-production",
                init_process_enabled=True,
            ),
            port_mappings=self.port_mappings,
            command=["./api_entrypoint.sh"],
            health_check=api_health_check,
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
            "api-ecs-service-production",
            cluster=self.ecs_cluster,
            cpu=256,
            memory_limit_mib=512,
            desired_count=2,
            task_definition=self.service_task_definition,
            protocol=aws_elasticloadbalancingv2.ApplicationProtocol.HTTPS,
        )
