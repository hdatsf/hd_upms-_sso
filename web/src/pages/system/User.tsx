import { useCallback, useEffect, useState } from 'react';
import {
  Alert,
  App as AntdApp,
  Button,
  Card,
  Col,
  Form,
  Input,
  Modal,
  Popconfirm,
  Row,
  Select,
  Space,
  Switch,
  Table,
  Tag,
  Typography,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { PlusOutlined, ReloadOutlined, SearchOutlined } from '@ant-design/icons';
import { deptApi } from '../../api/dept';
import { roleApi } from '../../api/role';
import { userApi } from '../../api/user';
import { useAuth } from '../../auth/AuthContext';
import { usePermission } from '../../auth/usePermission';
import DeptTreeSelect from '../../components/DeptTreeSelect';
import { PERM } from '../../constants/permissions';
import type { PageResult } from '../../types/api';
import type { DeptNode, RoleOption, UserVO } from '../../types/system';
import { errorMessage } from '../../utils/error';
import { formatDateTime } from '../../utils/format';

const { Text } = Typography;

interface UserFilters {
  username?: string;
  status?: number;
  deptId?: string;
}

interface UserFormValues {
  username: string;
  password?: string;
  nickname: string;
  deptId: string;
  status: number;
}

interface FilterFormValues {
  username?: string;
  status?: number;
  deptId?: string;
}

const EMPTY_PAGE: PageResult<UserVO> = { records: [], total: 0, size: 10, current: 1 };

export default function UserPage() {
  const { message, modal } = AntdApp.useApp();
  const { user } = useAuth();
  const { hasPerm, hasAny } = usePermission();

  const [filters, setFilters] = useState<UserFilters>({});
  const [page, setPage] = useState({ current: 1, size: 10 });
  const [result, setResult] = useState<PageResult<UserVO>>(EMPTY_PAGE);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [deptTree, setDeptTree] = useState<DeptNode[]>([]);

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<UserVO | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [form] = Form.useForm<UserFormValues>();
  const [filterForm] = Form.useForm<FilterFormValues>();

  const [assignOpen, setAssignOpen] = useState(false);
  const [assignUser, setAssignUser] = useState<UserVO | null>(null);
  const [roleOptions, setRoleOptions] = useState<RoleOption[]>([]);
  const [selectedRoleIds, setSelectedRoleIds] = useState<string[]>([]);
  const [assignLoading, setAssignLoading] = useState(false);
  const [assignSubmitting, setAssignSubmitting] = useState(false);

  const canLoadDept = hasAny(PERM.dept.list, PERM.user.add, PERM.user.edit);
  const canOperate = hasAny(PERM.user.edit, PERM.user.remove, PERM.user.status, PERM.user.reset, PERM.user.assign);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await userApi.page({ ...filters, current: page.current, size: page.size });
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
    if (!canLoadDept) return;
    deptApi
      .tree()
      .then(setDeptTree)
      .catch(() => setDeptTree([]));
  }, [canLoadDept]);

  const handleSearch = (values: FilterFormValues) => {
    setFilters({
      username: values.username?.trim() || undefined,
      status: values.status,
      deptId: values.deptId,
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

  const openEdit = (record: UserVO) => {
    setEditing(record);
    setModalOpen(true);
  };

  useEffect(() => {
    if (!modalOpen) return;
    form.resetFields();
    if (editing) {
      form.setFieldsValue({
        username: editing.username,
        nickname: editing.nickname,
        deptId: editing.deptId,
        status: editing.status,
      });
    } else {
      form.setFieldsValue({ status: 1 });
    }
  }, [modalOpen, editing, form]);

  const submitForm = async () => {
    let values: UserFormValues;
    try {
      values = await form.validateFields();
    } catch {
      return;
    }
    setSubmitting(true);
    try {
      if (editing) {
        await userApi.update(editing.id, {
          username: values.username,
          nickname: values.nickname,
          deptId: values.deptId,
          status: values.status as 0 | 1,
        });
        message.success('用户已更新');
      } else {
        await userApi.create({
          username: values.username,
          password: values.password,
          nickname: values.nickname,
          deptId: values.deptId,
          status: values.status as 0 | 1,
        });
        message.success('用户已创建');
      }
      setModalOpen(false);
      await load();
    } catch (submitError) {
      message.error(errorMessage(submitError));
    } finally {
      setSubmitting(false);
    }
  };

  const handleStatusChange = (record: UserVO) => {
    const nextStatus = record.status === 1 ? 0 : 1;
    modal.confirm({
      title: nextStatus === 1 ? '确认启用该用户？' : '确认停用该用户？',
      content: `用户：${record.username}`,
      okText: '确定',
      cancelText: '取消',
      onOk: async () => {
        try {
          await userApi.updateStatus(record.id, nextStatus);
          message.success('状态已更新');
          await load();
        } catch (statusError) {
          message.error(errorMessage(statusError));
        }
      },
    });
  };

  const handleResetPassword = async (record: UserVO) => {
    try {
      await userApi.resetPassword(record.id);
      message.success(`已重置 ${record.username} 的密码为 123456`);
    } catch (resetError) {
      message.error(errorMessage(resetError));
    }
  };

  const handleDelete = async (record: UserVO) => {
    try {
      await userApi.remove(record.id);
      message.success('用户已删除');
      await load();
    } catch (deleteError) {
      message.error(errorMessage(deleteError));
    }
  };

  const openAssign = async (record: UserVO) => {
    setAssignUser(record);
    setAssignOpen(true);
    setAssignLoading(true);
    setSelectedRoleIds([]);
    try {
      const [roles, ids] = await Promise.all([roleApi.list(), userApi.roleIds(record.id)]);
      setRoleOptions(roles);
      setSelectedRoleIds(ids ?? []);
    } catch (assignError) {
      message.error(errorMessage(assignError));
    } finally {
      setAssignLoading(false);
    }
  };

  const submitAssign = async () => {
    if (!assignUser) return;
    setAssignSubmitting(true);
    try {
      await userApi.assignRoles(assignUser.id, selectedRoleIds);
      message.success('角色分配成功');
      setAssignOpen(false);
      await load();
    } catch (assignError) {
      message.error(errorMessage(assignError));
    } finally {
      setAssignSubmitting(false);
    }
  };

  const columns: ColumnsType<UserVO> = [
    { title: '用户名', dataIndex: 'username', width: 120, fixed: 'left' },
    { title: '昵称', dataIndex: 'nickname', width: 140 },
    { title: '部门', dataIndex: 'deptName', width: 140, render: (value: string) => value || '-' },
    {
      title: '角色',
      dataIndex: 'roleNames',
      width: 200,
      render: (names: string[]) =>
        names && names.length > 0 ? (
          <Space size={[4, 4]} wrap>
            {names.map((name) => (
              <Tag key={name} color="blue">
                {name}
              </Tag>
            ))}
          </Space>
        ) : (
          <Text type="secondary">未分配</Text>
        ),
    },
    {
      title: '状态',
      dataIndex: 'status',
      width: 100,
      render: (status: number, record) => (
        <Switch
          size="small"
          checked={status === 1}
          checkedChildren="启用"
          unCheckedChildren="停用"
          disabled={!hasPerm(PERM.user.status) || record.id === user?.id}
          onChange={() => handleStatusChange(record)}
        />
      ),
    },
    { title: '创建时间', dataIndex: 'createTime', width: 170, render: (value: string) => formatDateTime(value) },
  ];

  if (canOperate) {
    columns.push({
      title: '操作',
      key: 'actions',
      width: 320,
      fixed: 'right',
      render: (_, record) => {
        const isSelf = record.id === user?.id;
        return (
          <Space size={0} wrap>
            {hasPerm(PERM.user.edit) && (
              <Button type="link" size="small" onClick={() => openEdit(record)}>
                编辑
              </Button>
            )}
            {hasPerm(PERM.user.assign) && (
              <Button type="link" size="small" onClick={() => void openAssign(record)}>
                分配角色
              </Button>
            )}
            {hasPerm(PERM.user.reset) && (
              <Popconfirm
                title="重置密码"
                description={`确认将 ${record.username} 的密码重置为 123456？`}
                okText="重置"
                cancelText="取消"
                onConfirm={() => handleResetPassword(record)}
              >
                <Button type="link" size="small">
                  重置密码
                </Button>
              </Popconfirm>
            )}
            {hasPerm(PERM.user.remove) &&
              (isSelf ? (
                <Button type="link" size="small" disabled>
                  删除
                </Button>
              ) : (
                <Popconfirm
                  title="删除用户"
                  description={`确认删除用户 ${record.username}？`}
                  okText="删除"
                  okButtonProps={{ danger: true }}
                  cancelText="取消"
                  onConfirm={() => handleDelete(record)}
                >
                  <Button type="link" size="small" danger>
                    删除
                  </Button>
                </Popconfirm>
              ))}
          </Space>
        );
      },
    });
  }

  return (
    <div className="page-stack">
      <Card variant="borderless">
        <Form<FilterFormValues> form={filterForm} layout="inline" onFinish={handleSearch} className="table-toolbar">
          <Form.Item name="username" label="用户名">
            <Input placeholder="请输入用户名" allowClear onPressEnter={() => filterForm.submit()} />
          </Form.Item>
          <Form.Item name="status" label="状态">
            <Select
              placeholder="全部"
              allowClear
              style={{ width: 120 }}
              options={[
                { value: 1, label: '启用' },
                { value: 0, label: '停用' },
              ]}
            />
          </Form.Item>
          {canLoadDept && (
            <Form.Item name="deptId" label="部门">
              <DeptTreeSelect tree={deptTree} placeholder="全部部门" style={{ width: 200 }} />
            </Form.Item>
          )}
          <Form.Item>
            <Space>
              <Button type="primary" htmlType="submit" icon={<SearchOutlined />}>
                查询
              </Button>
              <Button icon={<ReloadOutlined />} onClick={handleReset}>
                重置
              </Button>
              {hasPerm(PERM.user.add) && (
                <Button type="primary" icon={<PlusOutlined />} onClick={openCreate}>
                  新增用户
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
          message="用户列表加载失败"
          description={error}
          action={
            <Button size="small" danger onClick={() => void load()}>
              重试
            </Button>
          }
        />
      )}

      <Card variant="borderless">
        <Table<UserVO>
          rowKey="id"
          columns={columns}
          dataSource={result.records}
          loading={loading}
          scroll={{ x: 1100 }}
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
        title={editing ? '编辑用户' : '新增用户'}
        open={modalOpen}
        onCancel={() => setModalOpen(false)}
        onOk={() => void submitForm()}
        confirmLoading={submitting}
        okText="保存"
        cancelText="取消"
      >
        <Form<UserFormValues> form={form} layout="vertical">
          <Form.Item
            name="username"
            label="用户名"
            rules={[
              { required: true, message: '请输入用户名' },
              { pattern: /^[0-9]{6}$/, message: '用户名必须为 6 位数字' },
            ]}
          >
            <Input placeholder="6 位数字，如 100001" disabled={!!editing} maxLength={6} />
          </Form.Item>
          {!editing && (
            <Form.Item
              name="password"
              label="初始密码"
              extra="留空则默认使用 123456"
              rules={[{ min: 6, max: 64, message: '密码长度必须为 6-64 位' }]}
            >
              <Input.Password placeholder="请输入初始密码（可选）" autoComplete="new-password" />
            </Form.Item>
          )}
          <Form.Item
            name="nickname"
            label="昵称"
            rules={[
              { required: true, message: '请输入昵称' },
              { max: 50, message: '昵称长度不能超过 50' },
            ]}
          >
            <Input placeholder="请输入昵称" />
          </Form.Item>
          <Form.Item
            name="deptId"
            label="所属部门"
            rules={[{ required: true, message: '请选择所属部门' }]}
          >
            <DeptTreeSelect tree={deptTree} placeholder="请选择部门" />
          </Form.Item>
          <Form.Item name="status" label="状态" rules={[{ required: true, message: '请选择状态' }]}>
            <Select
              options={[
                { value: 1, label: '启用' },
                { value: 0, label: '停用' },
              ]}
            />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title={`分配角色${assignUser ? ` - ${assignUser.username}` : ''}`}
        open={assignOpen}
        onCancel={() => setAssignOpen(false)}
        onOk={() => void submitAssign()}
        confirmLoading={assignSubmitting}
        okButtonProps={{ disabled: assignLoading }}
        okText="保存"
        cancelText="取消"
      >
        <Select
          mode="multiple"
          style={{ width: '100%' }}
          placeholder="请选择角色（可多选）"
          loading={assignLoading}
          value={selectedRoleIds}
          onChange={(values: string[]) => setSelectedRoleIds(values)}
          optionFilterProp="label"
          options={roleOptions.map((role) => ({
            value: role.id,
            label: `${role.roleName}（${role.roleCode}）${role.status === 1 ? '' : '（停用）'}`,
          }))}
        />
        <Row style={{ marginTop: 8 }}>
          <Col>
            <Text type="secondary" style={{ fontSize: 12 }}>
              不选择任何角色表示清空该用户的角色绑定。
            </Text>
          </Col>
        </Row>
      </Modal>
    </div>
  );
}
