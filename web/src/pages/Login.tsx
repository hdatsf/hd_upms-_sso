import { useEffect, useState } from 'react';
import { Alert, App as AntdApp, Button, Card, Form, Input, Typography } from 'antd';
import { LockOutlined, UserOutlined } from '@ant-design/icons';
import { useNavigate, useSearchParams } from '@umijs/max';
import { useAuth } from '../auth/AuthContext';
import { errorMessage } from '../utils/error';
import { safeRedirect } from '../utils/redirect';
import { getAccessToken } from '../utils/token';

const { Title, Paragraph, Text } = Typography;

interface LoginForm {
  username: string;
  password: string;
}

export default function Login() {
  const [loading, setLoading] = useState(false);
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const { login } = useAuth();
  const { message } = AntdApp.useApp();
  const redirect = safeRedirect(searchParams.get('redirect'));

  useEffect(() => {
    if (getAccessToken()) {
      navigate('/dashboard', { replace: true });
    }
  }, [navigate]);

  const handleSubmit = async (values: LoginForm) => {
    setLoading(true);
    try {
      await login({ username: values.username.trim(), password: values.password });
      message.success('登录成功');
      navigate(redirect, { replace: true });
    } catch (error) {
      message.error(errorMessage(error));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="login-page">
      <Card className="login-card" variant="borderless">
        <div className="login-brand">
          <span className="app-logo-mark large">U</span>
          <Title level={3} style={{ margin: '12px 0 4px' }}>
            UPMS 用户权限管理系统
          </Title>
          <Paragraph type="secondary" style={{ marginBottom: 0 }}>
            请使用系统账号登录
          </Paragraph>
        </div>

        <Alert
          type="info"
          showIcon
          style={{ marginBottom: 20 }}
          message="默认管理员账号"
          description="admin / admin123（首次部署后请及时修改密码）"
        />

        <Form<LoginForm> layout="vertical" size="large" onFinish={handleSubmit}>
          <Form.Item
            label="用户名"
            name="username"
            rules={[
              { required: true, message: '请输入用户名' },
              { max: 32, message: '用户名长度不能超过 32' },
            ]}
          >
            <Input prefix={<UserOutlined />} placeholder="请输入用户名" autoComplete="username" />
          </Form.Item>
          <Form.Item
            label="密码"
            name="password"
            rules={[
              { required: true, message: '请输入密码' },
              { max: 64, message: '密码长度不能超过 64' },
            ]}
          >
            <Input.Password
              prefix={<LockOutlined />}
              placeholder="请输入密码"
              autoComplete="current-password"
            />
          </Form.Item>
          <Form.Item style={{ marginBottom: 12 }}>
            <Button type="primary" htmlType="submit" block loading={loading} disabled={loading}>
              登录
            </Button>
          </Form.Item>
        </Form>

        <Text type="secondary" style={{ fontSize: 12 }}>
          登录后按角色权限渲染菜单与操作按钮。
        </Text>
      </Card>
    </div>
  );
}
