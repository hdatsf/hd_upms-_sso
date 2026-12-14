import { Alert, Button, Space } from 'antd';

interface ErrorStateProps {
  message: string;
  onRetry?: () => void;
}

export default function ErrorState({ message, onRetry }: ErrorStateProps) {
  return (
    <Alert
      type="error"
      showIcon
      message="加载失败"
      description={message}
      action={
        onRetry ? (
          <Space>
            <Button size="small" danger onClick={onRetry}>
              重试
            </Button>
          </Space>
        ) : undefined
      }
    />
  );
}
