import { Spin, Typography } from 'antd';

export default function PageLoading({ text = '加载中...' }: { text?: string }) {
  return (
    <div className="page-loading">
      <Spin size="large" />
      <Typography.Text type="secondary">{text}</Typography.Text>
    </div>
  );
}
