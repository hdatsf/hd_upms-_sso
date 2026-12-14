import { useCallback, useEffect, useState } from 'react';
import {
  Alert,
  App as AntdApp,
  Button,
  Card,
  Form,
  Input,
  Modal,
  Popconfirm,
  Select,
  Space,
  Table,
  Typography,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { PlusOutlined, ReloadOutlined, SearchOutlined } from '@ant-design/icons';
import { permissionApi } from '../../api/permission';
import { usePermission } from '../../auth/usePermission';
import { PERM } from '../../constants/permissions';
import type { PageResult } from '../../types/api';
import type { MenuOption, PermissionVO } from '../../types/system';
import { errorMessage } from '../../utils/error';
import { formatDateTime } from '../../utils/format';

const { Text } = Typography;

interface PermissionFilters {
  code?: string;
  name?: string;
  menuId?: string;
}

interface PermissionFormValues {
  code: string;
  name: string;
  menuId?: string;
  remark?: string;
}

const EMPTY_PAGE: PageResult<PermissionVO> = { records: [], total: 0, size: 10, current: 1 };

export default function PermissionPage() {
  const { message } = AntdApp.useApp();
  const { hasPerm, hasAny } = usePermission();

  const [filters, setFilters] = useState<PermissionFilters>({});
  const [page, setPage] = useState({ current: 1, size: 10 });
  const [result, setResult] = useState<PageResult<PermissionVO>>(EMPTY_PAGE);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [menuOptions, setMenuOptions] = useState<MenuOption[]>([]);

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<PermissionVO | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [form] = Form.useForm<PermissionFormValues>();
  const [filterForm] = Form.useForm<PermissionFilters>();

  const canOperate = hasAny(PERM.permission.add, PERM.permission.edit, PERM.permission.remove);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await permissionApi.page({ ...filters, current: page.current, size: page.size });
      setResult(data);
    } catch (loadError) {
      setError(errorMessage(loadError));
    } finally {
      setLoading(false);
    }
  }, [filters, page]);

  useEffect(() => {
    void load();
  }, [load]);

  useEffect(() => {
    permissionApi
      .menuOptions()
      .then(setMenuOptions)
      .catch(() => setMenuOptions([]));
  }, []);

  const handleSearch = (values: PermissionFilters) => {
    setFilters({
      code: values.code?.trim() || undefined,
      name: values.name?.trim() || undefined,
      menuId: values.menuId,
    });
    setPage((prev) => ({ ...prev, current: 1 }));
  };

  const handleReset = () => {
    filterForm.resetFields();
    setFilters({});
    setPage((prev) => ({ ...prev, current: 1 }));
  };

  const openCreate = () => {
    setEditing(null);
    setModalOpen(true);
  };

  const openEdit = (record: PermissionVO) => {
    setEditing(record);
    setModalOpen(true);
  };

  useEffect(() => {
    if (!modalOpen) return;
    form.resetFields();
    if (editing) {
      form.setFieldsValue({
        code: editing.code,
        name: editing.name,
        menuId: editing.menuId ?? undefined,
        remark: editing.remark ?? undefined,
      });
    }
  }, [modalOpen, editing, form]);

  const submitForm = async () => {
    let values: PermissionFormValues;
    try {
      values = await form.validateFields();
    } catch {
      return;
    }
    setSubmitting(true);
    try {
      const payload = {
        code: values.code.trim(),
        name: values.name.trim(),
        menuId: values.menuId ?? null,
        remark: values.remark?.trim() || undefined,
      };
      if (editing) {
        await permissionApi.update(editing.id, payload);
        message.success('权限码已更新');
      } else {
        await permissionApi.create(payload);
        message.success('权限码已创建');
      }
      setModalOpen(false);
      await load();
    } catch (submitError) {
      message.error(errorMessage(submitError));
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async (record: PermissionVO) => {
    try {
      await permissionApi.remove(record.id);
      message.success('权限码已删除');
      await load();
    } catch (deleteError) {
      message.error(errorMessage(deleteError));
    }
  };

  const columns: ColumnsType<PermissionVO> = [
    {
      title: '权限码',
      dataIndex: 'code',
      width: 220,
      fixed: 'left',
      render: (value: string) => <Text code>{value}</Text>,
    },
    { title: '权限名称', dataIndex: 'name', width: 160 },
    {
      title: '所属菜单',
      dataIndex: 'menuName',
      width: 160,
      render: (value?: string) => value || '未归属',
    },
    {
      title: '备注',
      dataIndex: 'remark',
      width: 240,
      render: (value?: string) => value || '-',
    },
    { title: '创建时间', dataIndex: 'createTime', width: 170, render: (value: string) => formatDateTime(value) },
  ];

  if (canOperate) {
    columns.push({
      title: '操作',
      key: 'actions',
      width: 160,
      fixed: 'right',
      render: (_, record) => (
        <Space size={0} wrap>
          {hasPerm(PERM.permission.edit) && (
            <Button type="link" size="small" onClick={() => openEdit(record)}>
              编辑
            </Button>
          )}
          {hasPerm(PERM.permission.remove) && (
            <Popconfirm
              title="删除权限码"
              description={`确认删除权限码 ${record.code}？已被角色绑定或被 F 菜单引用时将无法删除。`}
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
        <Form<PermissionFilters>
          form={filterForm}
          layout="inline"
          onFinish={handleSearch}
          className="table-toolbar"
        >
          <Form.Item name="code" label="权限码">
            <Input placeholder="请输入权限码" allowClear />
          </Form.Item>
          <Form.Item name="name" label="权限名称">
            <Input placeholder="请输入权限名称" allowClear />
          </Form.Item>
          <Form.Item name="menuId" label="所属菜单">
            <Select
              placeholder="全部"
              allowClear
              style={{ width: 180 }}
              options={menuOptions.map((menu) => ({ value: menu.id, label: menu.menuName }))}
            />
          </Form.Item>
          <Form.Item>
            <Space>
              <Button type="primary" htmlType="submit" icon={<SearchOutlined />}>
                查询
              </Button>
              <Button icon={<ReloadOutlined />} onClick={handleReset}>
                重置
              </Button>
              {hasPerm(PERM.permission.add) && (
                <Button type="primary" icon={<PlusOutlined />} onClick={openCreate}>
                  新增权限码
                </Button>
              )}
            </Space>
          </Form.Item>
        </Form>
      </Card>

      {error && (
        <Alert
          type="error"
          showIcon
          message="权限码列表加载失败"
          description={error}
          action={
            <Button size="small" danger onClick={() => void load()}>
              重试
            </Button>
          }
        />
      )}

      <Card variant="borderless">
        <Table<PermissionVO>
          rowKey="id"
          columns={columns}
          dataSource={result.records}
          loading={loading}
          scroll={{ x: 950 }}
          pagination={{
            current: result.current,
            pageSize: result.size,
            total: result.total,
            showSizeChanger: true,
            showTotal: (total) => `共 ${total} 条`,
            onChange: (current, size) => setPage({ current, size }),
          }}
        />
      </Card>

      <Modal
        title={editing ? '编辑权限码' : '新增权限码'}
        open={modalOpen}
        onCancel={() => setModalOpen(false)}
        onOk={() => void submitForm()}
        confirmLoading={submitting}
        okText="保存"
        cancelText="取消"
      >
        {editing && (
          <Alert
            type="warning"
            showIcon
            style={{ marginBottom: 16 }}
            message="修改权限码不会自动同步"
            description="已关联的 F 菜单 perms 与后端接口注解不会自动改写，请确认影响后再修改。"
          />
        )}
        <Form<PermissionFormValues> form={form} layout="vertical">
          <Form.Item
            name="code"
            label="权限码"
            rules={[
              { required: true, message: '请输入权限码' },
              { max: 100, message: '权限码长度不能超过 100' },
              { pattern: /^\S+$/, message: '权限码不能包含空白字符' },
            ]}
          >
            <Input placeholder="如 system:user:add" />
          </Form.Item>
          <Form.Item
            name="name"
            label="权限名称"
            rules={[
              { required: true, message: '请输入权限名称' },
              { max: 50, message: '权限名称长度不能超过 50' },
            ]}
          >
            <Input placeholder="请输入权限名称" />
          </Form.Item>
          <Form.Item name="menuId" label="所属菜单">
            <Select
              placeholder="请选择所属菜单（可选）"
              allowClear
              options={menuOptions.map((menu) => ({ value: menu.id, label: menu.menuName }))}
            />
          </Form.Item>
          <Form.Item name="remark" label="备注" rules={[{ max: 255, message: '备注长度不能超过 255' }]}>
            <Input.TextArea rows={3} placeholder="请输入备注（可选）" />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
}
