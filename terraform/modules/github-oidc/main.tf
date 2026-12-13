data "aws_region" "current" {}

# 계정당 URL별로 1개만 만들 수 있어 기존 provider를 참조한다 (destroy 시에도 지우지 않음)
data "aws_iam_openid_connect_provider" "github" {
  url = "https://token.actions.githubusercontent.com"
}

locals {
  oidc_host = "token.actions.githubusercontent.com"
}

data "aws_iam_policy_document" "backend_trust" {
  statement {
    actions = ["sts:AssumeRoleWithWebIdentity"]

    principals {
      type        = "Federated"
      identifiers = [data.aws_iam_openid_connect_provider.github.arn]
    }

    condition {
      test     = "StringEquals"
      variable = "${local.oidc_host}:aud"
      values   = ["sts.amazonaws.com"]
    }

    condition {
      test     = "StringEquals"
      variable = "${local.oidc_host}:sub"
      values   = ["repo:${var.backend_repository}:ref:refs/heads/${var.backend_branch}"]
    }
  }
}

resource "aws_iam_role" "backend_deploy" {
  name               = "${var.name_prefix}-gha-backend-deploy"
  assume_role_policy = data.aws_iam_policy_document.backend_trust.json
}

data "aws_iam_policy_document" "backend_deploy" {
  statement {
    sid     = "SendCommandToAppServer"
    actions = ["ssm:SendCommand"]
    resources = [
      var.app_instance_arn,
      "arn:aws:ssm:${data.aws_region.current.region}::document/AWS-RunShellScript",
    ]
  }

  statement {
    sid       = "ReadCommandResult"
    actions   = ["ssm:GetCommandInvocation", "ssm:ListCommandInvocations"]
    resources = ["*"]
  }
}

resource "aws_iam_role_policy" "backend_deploy" {
  name   = "deploy"
  role   = aws_iam_role.backend_deploy.id
  policy = data.aws_iam_policy_document.backend_deploy.json
}

data "aws_iam_policy_document" "frontend_trust" {
  statement {
    actions = ["sts:AssumeRoleWithWebIdentity"]

    principals {
      type        = "Federated"
      identifiers = [data.aws_iam_openid_connect_provider.github.arn]
    }

    condition {
      test     = "StringEquals"
      variable = "${local.oidc_host}:aud"
      values   = ["sts.amazonaws.com"]
    }

    condition {
      test     = "StringEquals"
      variable = "${local.oidc_host}:sub"
      values   = ["repo:${var.frontend_repository}:ref:refs/heads/${var.frontend_branch}"]
    }
  }
}

resource "aws_iam_role" "frontend_deploy" {
  name               = "${var.name_prefix}-gha-frontend-deploy"
  assume_role_policy = data.aws_iam_policy_document.frontend_trust.json
}

data "aws_iam_policy_document" "frontend_deploy" {
  statement {
    sid       = "ListBucket"
    actions   = ["s3:ListBucket"]
    resources = [var.frontend_bucket_arn]
  }

  statement {
    sid       = "SyncObjects"
    actions   = ["s3:GetObject", "s3:PutObject", "s3:DeleteObject"]
    resources = ["${var.frontend_bucket_arn}/*"]
  }

  statement {
    sid       = "InvalidateCache"
    actions   = ["cloudfront:CreateInvalidation", "cloudfront:GetInvalidation"]
    resources = [var.distribution_arn]
  }
}

resource "aws_iam_role_policy" "frontend_deploy" {
  name   = "deploy"
  role   = aws_iam_role.frontend_deploy.id
  policy = data.aws_iam_policy_document.frontend_deploy.json
}
