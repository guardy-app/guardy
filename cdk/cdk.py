from api_stack import MakeStacks
from aws_cdk import App

app = App()
MakeStacks(scope=app, construct_id="api-service-production")
app.synth()
