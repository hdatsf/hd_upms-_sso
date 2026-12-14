import { Tag } from 'antd';

export default function StatusTag({ status }: { status: number }) {
  return status === 1 ? <Tag color="success">启用</Tag> : <Tag>停用</Tag>;
}
