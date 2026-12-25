<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <title>邮箱验证码</title>
</head>
<body style="margin:0;padding:0;background-color:#f5f7fa;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI','Microsoft YaHei',Arial,sans-serif;">
<table role="presentation" width="100%" cellpadding="0" cellspacing="0" style="background-color:#f5f7fa;padding:32px 16px;">
    <tr>
        <td align="center">
            <table role="presentation" width="100%" cellpadding="0" cellspacing="0"
                   style="max-width:560px;background-color:#ffffff;border-radius:8px;padding:32px;">
                <tr>
                    <td style="font-size:20px;font-weight:600;color:#1f2937;padding-bottom:16px;">
                        邮箱验证码
                    </td>
                </tr>
                <tr>
                    <td style="font-size:14px;line-height:24px;color:#4b5563;">
                        您好，您正在进行邮箱验证，本次验证码为：
                    </td>
                </tr>
                <tr>
                    <td style="padding:20px 0;font-size:32px;font-weight:700;letter-spacing:8px;color:#2563eb;">
                        ${code?html}
                    </td>
                </tr>
                <tr>
                    <td style="font-size:14px;line-height:24px;color:#4b5563;">
                        验证码 <strong>${expireMinutes}</strong> 分钟内有效，请勿泄露给他人。
                    </td>
                </tr>
                <tr>
                    <td style="font-size:12px;line-height:20px;color:#9ca3af;padding-top:24px;border-top:1px solid #e5e7eb;">
                        如果这不是您本人的操作，请忽略本邮件。
                    </td>
                </tr>
            </table>
        </td>
    </tr>
</table>
</body>
</html>
