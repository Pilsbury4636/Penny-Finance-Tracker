# Put Penny online

One EC2 server runs Caddy (HTTPS and the website) and the API. The database is on RDS, where only that server can
reach it. The secrets are in Parameter Store. Expect about $25 a month in `us-east-2`; check AWS's own prices.

Use the region **US East (Ohio)** for everything: the free plan of this account only allows that one. For another region, change `AWS_REGION` in `penny.service`.

## Once

1. **Account.** Create an AWS account and turn on MFA for your sign-in. The newer accounts, which have projects and a
   Team page, need no admin user in IAM. Don't join AWS Organizations on the free plan: that ends the plan.
2. **Budget.** Billing > Budgets: a monthly cost budget of $30 that emails you at 50%, 80% and 100%. Do this first.
3. **Role.** IAM > Roles > Create role, for the EC2 service, named `penny-server`. Then add this inline policy:

   ```json
   {
     "Version": "2012-10-17",
     "Statement": [{
       "Effect": "Allow",
       "Action": "ssm:GetParameter",
       "Resource": "arn:aws:ssm:*:*:parameter/penny/*"
     }]
   }
   ```

4. **Server.** EC2 > Launch instance:
   - Ubuntu Server 26.04 LTS, architecture **64-bit (Arm)**, type `t4g.micro`, 16 GB gp3 disk
   - a key pair named `penny`. Make it with `ssh-keygen -t ed25519 -f $HOME\.ssh\penny.pem` and import the `.pub` file.
     Never put the key in this project.
   - security group: SSH from **My IP** only, HTTP and HTTPS from anywhere
   - Advanced details > IAM instance profile: `penny-server`
5. **Fixed address.** EC2 > Elastic IPs: allocate one and associate it with the server.
6. **Database.** RDS > Create database:
   - PostgreSQL 16, single instance, `db.t4g.micro`, 20 GB gp3, storage autoscaling off
   - master username `finance`, and a password you make with the first command below
   - Connectivity: **Connect to an EC2 compute resource**, and pick the server. Public access: **No**.
   - Additional configuration: initial database name `finance`, backups kept 1 day (the free plan allows no more), deletion protection on
7. **Secrets.** Systems Manager > Parameter Store, all three with the type **SecureString**:
   - `/penny/DB_HOST`: the database's endpoint, without the port
   - `/penny/DB_PASSWORD`: the password from step 6
   - `/penny/JWT_SECRET`: a value you make with the second command below
8. **Domain.** Get one, and add two **A records** that point to the Elastic IP: one for the name itself and one for `www`.

```powershell
$b = New-Object byte[] 32; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); -join ($b | ForEach-Object { $_.ToString('x2') })
```

```powershell
$b = New-Object byte[] 32; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)
```

Use new values here, not the ones in your own `.env`.

## Publish by itself

Every push to `main` that passes the tests is published by [the workflow](../.github/workflows/tests.yml). GitHub proves
to AWS which repository and branch it is, and gets access for an hour. No key is stored. Once:

1. **Let the server take commands.** IAM > Roles > `penny-server`: add a second inline policy, `penny-commands`. This is
   Amazon's own policy for this without its access to every parameter:

   ```json
   {
     "Version": "2012-10-17",
     "Statement": [{
       "Effect": "Allow",
       "Action": [
         "ssm:UpdateInstanceInformation",
         "ssmmessages:CreateControlChannel", "ssmmessages:CreateDataChannel",
         "ssmmessages:OpenControlChannel", "ssmmessages:OpenDataChannel",
         "ec2messages:AcknowledgeMessage", "ec2messages:DeleteMessage", "ec2messages:FailMessage",
         "ec2messages:GetEndpoint", "ec2messages:GetMessages", "ec2messages:SendReply"
       ],
       "Resource": "*"
     }]
   }
   ```

2. **Let AWS recognize GitHub.** IAM > Identity providers > Add provider: OpenID Connect,
   `https://token.actions.githubusercontent.com`, audience `sts.amazonaws.com`.
3. **Role.** Create `penny-publish` with this trust policy. `gh api repos/OWNER/REPO/actions/oidc/customization/sub` shows
   the start of the `sub` value for your repository.

   ```json
   {
     "Version": "2012-10-17",
     "Statement": [{
       "Effect": "Allow",
       "Principal": { "Federated": "arn:aws:iam::ACCOUNT:oidc-provider/token.actions.githubusercontent.com" },
       "Action": "sts:AssumeRoleWithWebIdentity",
       "Condition": { "StringEquals": {
         "token.actions.githubusercontent.com:aud": "sts.amazonaws.com",
         "token.actions.githubusercontent.com:sub": "repo:OWNER@OWNER_ID/REPO@REPO_ID:ref:refs/heads/main"
       } }
     }]
   }
   ```

   And this inline policy. It can run any command, but only on this one server:

   ```json
   {
     "Version": "2012-10-17",
     "Statement": [
       {
         "Effect": "Allow",
         "Action": "ssm:SendCommand",
         "Resource": [
           "arn:aws:ec2:us-east-2:ACCOUNT:instance/SERVER_ID",
           "arn:aws:ssm:us-east-2::document/AWS-RunShellScript"
         ]
       },
       { "Effect": "Allow", "Action": "ssm:GetCommandInvocation", "Resource": "*" }
     ]
   }
   ```

4. **Tell GitHub.** Repository > Settings > Secrets and variables > Actions: `AWS_PUBLISH_ROLE` is the ARN of
   `penny-publish`, and `AWS_SERVER_ID` is the server's instance ID.

## Publish by hand

In the main folder. The first time takes a few minutes longer, because it also sets up the server.

```powershell
deploy\deploy.cmd penny.example.com $HOME\.ssh\penny.pem
```

If your home address changes, update **My IP** in the security group, or the upload can't connect.

## When something is wrong

Connect with `ssh -i $HOME\.ssh\penny.pem ubuntu@penny.example.com`, then:

- `sudo journalctl -u penny -n 50`: the API's log
- `sudo journalctl -u caddy -n 50`: the certificate and website log
