import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Alert,
  App as AntdApp,
  Button,
  Card,
  Form,
  Input,
  InputNumber,
  Modal,
  Popconfirm,
  Space,
  Table,
  TreeSelect,
  Typography,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import type { Key } from 'react';
import { PlusOutlined, ReloadOutlined } from '@ant-design/icons';
import { deptApi } from '../../api/dept';
import { usePermission } from '../../auth/usePermission';
import { PERM } from '../../constants/permissions';
import type { DeptNode, DeptPayload } from '../../types/system';
import { errorMessage } from '../../utils/error';

const { Text } = Typography;

interface DeptFormValues {
  parentId?: string;
  deptName: string;
  sort?: number;
}

interface DeptOption {
  value: string;
  title: string;
  children?: DeptOption[];
}

function collectIds(nodes: DeptNode[]): string[] {
  return nodes.flatMap((node) => [node.id, ...collectIds(node.children ?? [])]);
}

function excludeSubtree(nodes: DeptNode[], id: string): DeptNode[] {
  return nodes
    .filter((node) => node.id !== id)
    .map((node) => ({
      ...node,
      children: node.children ? excludeSubtree(node.children, id) : [],
    }));
}

function toOptions(nodes: DeptNode[]): DeptOption[] {
  return nodes.map((node) => {
    const children = toOptions(node.children ?? []);
    return {
      value: node.id,
      title: node.deptName,
      children: children.length > 0 ? children : undefined,
    };
  });
}

export default function DeptPage() {
  const { message } = AntdApp.useApp();
  const { hasPerm, hasAny } = usePermission();

  const [tree, setTree] = useState<DeptNode[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [expandedRowKeys, setExpandedRowKeys] = useState<Key[]>([]);

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<DeptNode | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [form] = Form.useForm<DeptFormValues>();

  const canOperate = hasAny(PERM.dept.add, PERM.dept.edit, PERM.dept.remove);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await deptApi.tree();
      setTree(data);
      setExpandedRowKeys(collectIds(data));
    } catch (loadError) {
      setError(errorMessage(loadError));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  const parentOptions = useMemo<DeptOption[]>(() => {
    const base = editing ? excludeSubtree(tree, editing.id) : tree;
    return [{ value: '0', title: '根部门' }, ...toOptions(base)];
  }, [tree, editing]);

  const [createParentId, setCreateParentId] = useState<string>('0');

  const openCreate = (parent?: DeptNode) => {
    setEditing(null);
    setCreateParentId(parent ? parent.id : '0');
    setModalOpen(true);
  };

  const openEdit = (record: DeptNode) => {
    setEditing(record);
    setModalOpen(true);
  };

  useEffect(() => {
    if (!modalOpen) return;
    form.resetFields();
    if (editing) {
      form.setFieldsValue({
        parentId: editing.parentId,
        deptName: editing.deptName,
        sort: editing.sort ?? undefined,
      });
    } else {
      form.setFieldsValue({ parentId: createParentId, sort: 1 });
    }
  }, [modalOpen, editing, createParentId, form]);

  const submitForm = async () => {
    let values: DeptFormValues;
    try {
      values = await form.validateFields();
    } catch {
      return;
    }
    const payload: DeptPayload = {
      parentId: values.parentId ?? '0',
      deptName: values.deptName.trim(),
      sort: values.sort ?? 0,
    };
    setSubmitting(true);
    try {
      if (editing) {
        await deptApi.update(editing.id, payload);
        message.success('部门已更新');
      } else {
        await deptApi.create(payload);
        message.success('部门已创建');
      }
      setModalOpen(false);
      await load();
    } catch (submitError) {
      message.error(errorMessage(submitError));
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async (record: DeptNode) => {
    try {
      await deptApi.remove(record.id);
      message.success('部门已删除');
      await load();
    } catch (deleteError) {
      message.error(errorMessage(deleteError));
    }
  };

  const columns: ColumnsType<DeptNode> = [
    { title: '部门名称', dataIndex: 'deptName', width: 280, fixed: 'left' },
    { title: '部门 ID', dataIndex: 'id', width: 110 },
    { title: '排序', dataIndex: 'sort', width: 100, render: (value?: number) => value ?? '-' },
    {
      title: '子部门数',
      key: 'childCount',
      width: 110,
      render: (_, record) => record.children?.length ?? 0,
    },
  ];

  if (canOperate) {
    columns.push({
      title: '操作',
      key: 'actions',
      width: 220,
      fixed: 'right',
      render: (_, record) => (
        <Space size={0} wrap>
          {hasPerm(PERM.dept.add) && (
            <Button type="link" size="small" onClick={() => openCreate(record)}>
              新增子级
            </Button>
          )}
          {hasPerm(PERM.dept.edit) && (
            <Button type="link" size="small" onClick={() => openEdit(record)}>
              编辑
            </Button>
          )}
          {hasPerm(PERM.dept.remove) && (
            <Popconfirm
              title="删除部门"
              description={`确认删除部门「${record.deptName}」？存在子部门或用户时将无法删除。`}
              okText="删除"
              okButtonProps={{ danger: true }}
              cancelText="取消"
              onConfirm={() => handleDelete(record)}
            >
              <Button type="link" size="small" danger>
                删除
              </Button>
            </Popconfirm>
          )}
        </Space>
      ),
    });
  }

  return (
    <div className="page-stack">
      <Card variant="borderless">
        <Space>
          <Button icon={<ReloadOutlined />} onClick={() => void load()}>
            刷新
          </Button>
          {hasPerm(PERM.dept.add) && (
            <Button type="primary" icon={<PlusOutlined />} onClick={() => openCreate()}>
              新增根部门
            </Button>
          )}
          <Text type="secondary">删除存在子部门或关联用户的部门会被后端拒绝。</Text>
        </Space>
      </Card>

      {error && (
        <Alert
          type="error"
          showIcon
          message="部门树加载失败"
          description={error}
          action={
            <Button size="small" danger onClick={() => void load()}>
              重试
            </Button>
          }
        />
      )}

      <Card variant="borderless">
        <Table<DeptNode>
          rowKey="id"
          columns={columns}
          dataSource={tree}
          loading={loading}
          pagination={false}
          scroll={{ x: 900 }}
          expandable={{
            expandedRowKeys,
            onExpandedRowsChange: (keys) => setExpandedRowKeys([...keys]),
          }}
        />
      </Card>

      <Modal
        title={editing ? '编辑部门' : '新增部门'}
        open={modalOpen}
        onCancel={() => setModalOpen(false)}
        onOk={() => void submitForm()}
        confirmLoading={submitting}
        okText="保存"
        cancelText="取消"
      >
        <Form<DeptFormValues> form={form} layout="vertical">
          <Form.Item name="parentId" label="上级部门">
            <TreeSelect
              treeData={parentOptions}
              placeholder="不选则作为根部门"
              allowClear
              showSearch
              treeNodeFilterProp="title"
            />
          </Form.Item>
          <Form.Item
            name="deptName"
            label="部门名称"
            rules={[
              { required: true, message: '请输入部门名称' },
              { max: 50, message: '部门名称长度不能超过 50' },
            ]}
          >
            <Input placeholder="请输入部门名称" />
          </Form.Item>
          <Form.Item name="sort" label="排序" rules={[{ type: 'number', min: 0, message: '排序不能为负数' }]}>
            <InputNumber min={0} style={{ width: '100%' }} placeholder="数字越小越靠前" />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
}
