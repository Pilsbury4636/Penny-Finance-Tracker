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

## Every time you want to publish

In the main folder. The first time takes a few minutes longer, because it also sets up the server.

```powershell
deploy\deploy.cmd penny.example.com $HOME\.ssh\penny.pem
```

If your home address changes, update **My IP** in the security group, or the upload can't connect.

## When something is wrong

Connect with `ssh -i $HOME\.ssh\penny.pem ubuntu@penny.example.com`, then:

- `sudo journalctl -u penny -n 50`: the API's log
- `sudo journalctl -u caddy -n 50`: the certificate and website log
