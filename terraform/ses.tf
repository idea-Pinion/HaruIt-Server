# ===== SES: 도메인 메일 발송 (noreply@도메인) =====
# 도메인 인증(DKIM)만 하면 이 도메인의 어떤 주소로든 보낼 수 있다.
# 새 계정은 샌드박스라 인증된 수신 주소로만 발송된다 → 프로덕션 접근은 콘솔에서 따로 신청.

locals {
  mail_from_address = "noreply@${var.domain_name}"
}

data "aws_caller_identity" "current" {}

resource "aws_sesv2_email_identity" "domain" {
  email_identity = var.domain_name
}

# Easy DKIM: SES가 준 토큰 3개를 CNAME으로 등록하면 몇 분 뒤 자동 인증된다
resource "aws_route53_record" "ses_dkim" {
  count = 3

  zone_id = data.aws_route53_zone.main.zone_id
  name    = "${aws_sesv2_email_identity.domain.dkim_signing_attributes[0].tokens[count.index]}._domainkey.${var.domain_name}"
  type    = "CNAME"
  ttl     = 600
  records = ["${aws_sesv2_email_identity.domain.dkim_signing_attributes[0].tokens[count.index]}.dkim.amazonses.com"]
}

# DMARC: 수신 측(Gmail 등)이 DKIM 결과를 믿고 받아 주도록 정책만 선언 (p=none: 거부 없이 관찰)
resource "aws_route53_record" "dmarc" {
  zone_id = data.aws_route53_zone.main.zone_id
  name    = "_dmarc.${var.domain_name}"
  type    = "TXT"
  ttl     = 600
  records = ["v=DMARC1; p=none;"]
}

# EC2 역할에 발송 권한: 키를 만들지 않고 인스턴스 역할(IMDSv2)로 인증한다.
# 샌드박스에서는 받는 주소의 identity에도 권한 검사를 하므로 resource는 identity/*로 두고,
# 보내는 주소를 noreply@도메인 하나로 조건을 건다.
data "aws_iam_policy_document" "app_ses_send" {
  statement {
    sid       = "SendAsNoreplyOnly"
    actions   = ["ses:SendEmail"]
    resources = ["arn:aws:ses:${var.aws_region}:${data.aws_caller_identity.current.account_id}:identity/*"]

    condition {
      test     = "StringEquals"
      variable = "ses:FromAddress"
      values   = [local.mail_from_address]
    }
  }
}

resource "aws_iam_role_policy" "app_ses_send" {
  name   = "${local.name_prefix}-app-ses-send"
  role   = module.app_server.role_name
  policy = data.aws_iam_policy_document.app_ses_send.json
}
