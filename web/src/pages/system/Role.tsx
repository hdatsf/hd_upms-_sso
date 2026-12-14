import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Alert,
  App as AntdApp,
  Button,
  Card,
  Checkbox,
  Divider,
  Empty,
  Form,
  Input,
  Modal,
  Popconfirm,
  Select,
  Space,
  Switch,
  Table,
  Tree,
  Typography,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import type { Key } from 'react';
import { PlusOutlined, ReloadOutlined, SearchOutlined } from '@ant-design/icons';
import { menuApi } from '../../api/menu';
import { permissionApi } from '../../api/permission';
import { roleApi } from '../../api/role';
import { usePermission } from '../../auth/usePermission';
import { PERM } from '../../constants/permissions';
import type { PageResult } from '../../types/api';
import type { MenuNode, MenuOption, PermissionOption, RoleVO } from '../../types/system';
import { errorMessage } from '../../utils/error';
import { formatDateTime } from '../../utils/format';

const { Text } = Typography;

interface RoleFilters {
  roleName?: string;
  roleCode?: string;
  status?: number;
}

interface RoleFormValues {
  roleName: string;
  roleCode: string;
  status: number;
  remark?: string;
}

interface RoleTreeOption {
  key: string;
  title: string;
  children?: RoleTreeOption[];
}

const EMPTY_PAGE: PageResult<RoleVO> = { records: [], total: 0, size: 10, current: 1 };

/** 初始化数据中的内置超级管理员角色：后端禁止停用/删除/改编码，前端同步禁用入口。 */
const BUILTIN_ROLE_CODE = 'SUPER_ADMIN';

function toMenuTreeData(nodes: MenuNode[]): RoleTreeOption[] {
  return nodes
    .filter((node) => node.menuType !== 'F')
    .map((node) => {
      const children = toMenuTreeData(node.children ?? []);
      return {
        key: node.id,
        title: node.menuName,
        children: children.length > 0 ? children : undefined,
      };
    });
}

function collectIds(nodes: MenuNode[]): string[] {
  return nodes.flatMap((node) => [node.id, ...collectIds(node.children ?? [])]);
}

export default function RolePage() {
  const { message, modal } = AntdApp.useApp();
  const { hasPerm, hasAny } = usePermission();

  const [filters, setFilters] = useState<RoleFilters>({});
  const [page, setPage] = useState({ current: 1, size: 10 });
  const [result, setResult] = useState<PageResult<RoleVO>>(EMPTY_PAGE);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<RoleVO | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [form] = Form.useForm<RoleFormValues>();
  const [filterForm] = Form.useForm<RoleFilters>();

  const [menuTree, setMenuTree] = useState<MenuNode[]>([]);
  const [menuTreeLoaded, setMenuTreeLoaded] = useState(false);

  const [menuModalOpen, setMenuModalOpen] = useState(false);
  const [menuTarget, setMenuTarget] = useState<RoleVO | null>(null);
  const [checkedMenuIds, setCheckedMenuIds] = useState<string[]>([]);
  const [menuLoading, setMenuLoading] = useState(false);
  const [menuSubmitting, setMenuSubmitting] = useState(false);
  const [expandedMenuKeys, setExpandedMenuKeys] = useState<Key[]>([]);

  const [permModalOpen, setPermModalOpen] = useState(false);
  const [permTarget, setPermTarget] = useState<RoleVO | null>(null);
  const [permissions, setPermissions] = useState<PermissionOption[]>([]);
  const [menuOptions, setMenuOptions] = useState<MenuOption[]>([]);
  const [selectedPermissionIds, setSelectedPermissionIds] = useState<string[]>([]);
  const [permLoading, setPermLoading] = useState(false);
  const [permSubmitting, setPermSubmitting] = useState(false);

  const canOperate = hasAny(
    PERM.role.edit,
    PERM.role.remove,
    PERM.role.status,
    PERM.role.assign,
  );

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await roleApi.page({ ...filters, current: page.current, size: page.size });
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

  const handleSearch = (values: RoleFilters) => {
    setFilters({
      roleName: values.roleName?.trim() || undefined,
      roleCode: values.roleCode?.trim() || undefined,
      status: values.status,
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

  const openEdit = (record: RoleVO) => {
    setEditing(record);
    setModalOpen(true);
  };

  useEffect(() => {
    if (!modalOpen) return;
    form.resetFields();
    if (editing) {
      form.setFieldsValue({
        roleName: editing.roleName,
        roleCode: editing.roleCode,
        status: editing.status,
        remark: editing.remark,
      });
    } else {
      form.setFieldsValue({ status: 1 });
    }
  }, [modalOpen, editing, form]);

  const submitForm = async () => {
    let values: RoleFormValues;
    try {
      values = await form.validateFields();
    } catch {
      return;
    }
    setSubmitting(true);
    try {
      if (editing) {
        await roleApi.update(editing.id, { ...values, status: values.status as 0 | 1 });
        message.success('角色已更新');
      } else {
        await roleApi.create({ ...values, status: values.status as 0 | 1 });
        message.success('角色已创建');
      }
      setModalOpen(false);
      await load();
    } catch (submitError) {
      message.error(errorMessage(submitError));
    } finally {
      setSubmitting(false);
    }
  };

  const handleStatusChange = (record: RoleVO) => {
    const nextStatus = record.status === 1 ? 0 : 1;
    modal.confirm({
      title: nextStatus === 1 ? '确认启用该角色？' : '确认停用该角色？',
      content: `角色：${record.roleName}`,
      okText: '确定',
      cancelText: '取消',
      onOk: async () => {
        try {
          await roleApi.updateStatus(record.id, nextStatus);
          message.success('状态已更新');
          await load();
        } catch (statusError) {
          message.error(errorMessage(statusError));
        }
      },
    });
  };

  const handleDelete = async (record: RoleVO) => {
    try {
      await roleApi.remove(record.id);
      message.success('角色已删除');
      await load();
    } catch (deleteError) {
      message.error(errorMessage(deleteError));
    }
  };

  const ensureMenuTree = async () => {
    if (menuTreeLoaded) return menuTree;
    const tree = await menuApi.tree();
    setMenuTree(tree);
    setMenuTreeLoaded(true);
    return tree;
  };

  const openAssignMenus = async (record: RoleVO) => {
    setMenuTarget(record);
    setMenuModalOpen(true);
    setMenuLoading(true);
    try {
      const tree = await ensureMenuTree();
      const ids = await roleApi.menuIds(record.id);
      setCheckedMenuIds(ids ?? []);
      setExpandedMenuKeys(collectIds(tree));
    } catch (assignError) {
      message.error(errorMessage(assignError));
    } finally {
      setMenuLoading(false);
    }
  };

  const submitAssignMenus = async () => {
    if (!menuTarget) return;
    setMenuSubmitting(true);
    try {
      await roleApi.assignMenus(menuTarget.id, checkedMenuIds);
      message.success('菜单分配成功');
      setMenuModalOpen(false);
    } catch (assignError) {
      message.error(errorMessage(assignError));
    } finally {
      setMenuSubmitting(false);
    }
  };

  const openAssignPermissions = async (record: RoleVO) => {
    setPermTarget(record);
    setPermModalOpen(true);
    setPermLoading(true);
    try {
      const [list, options, ids] = await Promise.all([
        permissionApi.list(),
        permissionApi.menuOptions(),
        roleApi.permissionIds(record.id),
      ]);
      setPermissions(list);
      setMenuOptions(options);
      setSelectedPermissionIds(ids ?? []);
    } catch (assignError) {
      message.error(errorMessage(assignError));
    } finally {
      setPermLoading(false);
    }
  };

  const submitAssignPermissions = async () => {
    if (!permTarget) return;
    setPermSubmitting(true);
    try {
      await roleApi.assignPermissions(permTarget.id, selectedPermissionIds);
      message.success('权限分配成功');
      setPermModalOpen(false);
    } catch (assignError) {
      message.error(errorMessage(assignError));
    } finally {
      setPermSubmitting(false);
    }
  };

  const menuTreeData = useMemo(() => toMenuTreeData(menuTree), [menuTree]);

  const permissionGroups = useMemo(() => {
    const menuNameMap = new Map(menuOptions.map((option) => [option.id, option.menuName]));
    const groups = new Map<string, { menuName: string; items: PermissionOption[] }>();
    for (const permission of permissions) {
      const key = permission.menuId ? String(permission.menuId) : 'none';
      const group = groups.get(key) ?? {
        menuName: permission.menuId ? menuNameMap.get(permission.menuId) ?? '其他菜单' : '未归属菜单',
        items: [],
      };
      group.items.push(permission);
      groups.set(key, group);
    }
    return Array.from(groups.entries()).map(([key, group]) => ({ key, ...group }));
  }, [permissions, menuOptions]);

  const togglePermission = (id: string, checked: boolean) => {
    setSelectedPermissionIds((prev) => (checked ? [...prev, id] : prev.filter((item) => item !== id)));
  };

  const toggleGroup = (items: PermissionOption[], checked: boolean) => {
    const ids = items.map((item) => item.id);
    setSelectedPermissionIds((prev) => {
      const rest = prev.filter((id) => !ids.includes(id));
      return checked ? [...rest, ...ids] : rest;
    });
  };

  const columns: ColumnsType<RoleVO> = [
    { title: '角色名称', dataIndex: 'roleName', width: 160, fixed: 'left' },
    { title: '角色编码', dataIndex: 'roleCode', width: 180 },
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
          disabled={!hasPerm(PERM.role.status) || record.roleCode === BUILTIN_ROLE_CODE}
          onChange={() => handleStatusChange(record)}
        />
      ),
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
      width: 300,
      fixed: 'right',
      render: (_, record) => (
        <Space size={0} wrap>
          {hasPerm(PERM.role.edit) && (
            <Button type="link" size="small" onClick={() => openEdit(record)}>
              编辑
            </Button>
          )}
          {hasPerm(PERM.role.assign) && (
            <>
              <Button type="link" size="small" onClick={() => void openAssignMenus(record)}>
                分配菜单
              </Button>
              <Button type="link" size="small" onClick={() => void openAssignPermissions(record)}>
                分配权限
              </Button>
            </>
          )}
          {hasPerm(PERM.role.remove) && record.roleCode !== BUILTIN_ROLE_CODE && (
            <Popconfirm
              title="删除角色"
              description={`确认删除角色 ${record.roleName}？`}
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
        <Form<RoleFilters> form={filterForm} layout="inline" onFinish={handleSearch} className="table-toolbar">
          <Form.Item name="roleName" label="角色名称">
            <Input placeholder="请输入角色名称" allowClear />
          </Form.Item>
          <Form.Item name="roleCode" label="角色编码">
            <Input placeholder="请输入角色编码" allowClear />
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
          <Form.Item>
            <Space>
              <Button type="primary" htmlType="submit" icon={<SearchOutlined />}>
                查询
              </Button>
              <Button icon={<ReloadOutlined />} onClick={handleReset}>
                重置
              </Button>
              {hasPerm(PERM.role.add) && (
                <Button type="primary" icon={<PlusOutlined />} onClick={openCreate}>
                  新增角色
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
          message="角色列表加载失败"
          description={error}
          action={
            <Button size="small" danger onClick={() => void load()}>
              重试
            </Button>
          }
        />
      )}

      <Card variant="borderless">
        <Table<RoleVO>
          rowKey="id"
          columns={columns}
          dataSource={result.records}
          loading={loading}
          scroll={{ x: 1000 }}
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
        title={editing ? '编辑角色' : '新增角色'}
        open={modalOpen}
        onCancel={() => setModalOpen(false)}
        onOk={() => void submitForm()}
        confirmLoading={submitting}
        okText="保存"
        cancelText="取消"
      >
        <Form<RoleFormValues> form={form} layout="vertical">
          <Form.Item
            name="roleName"
            label="角色名称"
            rules={[
              { required: true, message: '请输入角色名称' },
              { max: 50, message: '角色名称长度不能超过 50' },
            ]}
          >
            <Input placeholder="请输入角色名称" />
          </Form.Item>
          <Form.Item
            name="roleCode"
            label="角色编码"
            rules={[
              { required: true, message: '请输入角色编码' },
              { max: 50, message: '角色编码长度不能超过 50' },
              { pattern: /^[A-Za-z0-9_:-]+$/, message: '角色编码仅支持字母、数字、_、:、-' },
            ]}
          >
            <Input placeholder="如 SUPER_ADMIN" disabled={editing?.roleCode === BUILTIN_ROLE_CODE} />
          </Form.Item>
          <Form.Item name="status" label="状态" rules={[{ required: true, message: '请选择状态' }]}>
            <Select
              disabled={editing?.roleCode === BUILTIN_ROLE_CODE}
              options={[
                { value: 1, label: '启用' },
                { value: 0, label: '停用' },
              ]}
            />
          </Form.Item>
          <Form.Item name="remark" label="备注" rules={[{ max: 255, message: '备注长度不能超过 255' }]}>
            <Input.TextArea rows={3} placeholder="请输入备注（可选）" />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title={`分配菜单${menuTarget ? ` - ${menuTarget.roleName}` : ''}`}
        open={menuModalOpen}
        onCancel={() => setMenuModalOpen(false)}
        onOk={() => void submitAssignMenus()}
        confirmLoading={menuSubmitting}
        okButtonProps={{ disabled: menuLoading }}
        okText="保存"
        cancelText="取消"
        width={520}
      >
        {menuLoading ? (
          <div className="modal-loading">
            <Text type="secondary">正在加载菜单树...</Text>
          </div>
        ) : menuTreeData.length === 0 ? (
          <Empty description="暂无可分配菜单" />
        ) : (
          <>
            <Text type="secondary">仅展示目录与菜单；保存后后端会自动补齐父级目录。</Text>
            <Divider style={{ margin: '12px 0' }} />
            <Tree
              checkable
              selectable={false}
              treeData={menuTreeData}
              checkedKeys={checkedMenuIds}
              onCheck={(keys) => {
                const list = Array.isArray(keys) ? keys : keys.checked;
                setCheckedMenuIds(list.map(String));
              }}
              expandedKeys={expandedMenuKeys}
              onExpand={(keys) => setExpandedMenuKeys(keys)}
              height={320}
            />
          </>
        )}
      </Modal>

      <Modal
        title={`分配权限${permTarget ? ` - ${permTarget.roleName}` : ''}`}
        open={permModalOpen}
        onCancel={() => setPermModalOpen(false)}
        onOk={() => void submitAssignPermissions()}
        confirmLoading={permSubmitting}
        okButtonProps={{ disabled: permLoading }}
        okText="保存"
        cancelText="取消"
        width={720}
      >
        {permLoading ? (
          <div className="modal-loading">
            <Text type="secondary">正在加载权限码...</Text>
          </div>
        ) : permissionGroups.length === 0 ? (
          <Empty description="暂无可分配权限码" />
        ) : (
          <div className="permission-groups">
            {permissionGroups.map((group) => {
              const groupIds = group.items.map((item) => item.id);
              const selectedCount = groupIds.filter((id) => selectedPermissionIds.includes(id)).length;
              return (
                <Card
                  key={group.key}
                  size="small"
                  title={group.menuName}
                  extra={
                    <Checkbox
                      checked={selectedCount === groupIds.length && groupIds.length > 0}
                      indeterminate={selectedCount > 0 && selectedCount < groupIds.length}
                      onChange={(event) => toggleGroup(group.items, event.target.checked)}
                    >
                      全选
                    </Checkbox>
                  }
                >
                  <Space size={[16, 8]} wrap>
                    {group.items.map((item) => (
                      <Checkbox
                        key={item.id}
                        checked={selectedPermissionIds.includes(item.id)}
                        onChange={(event) => togglePermission(item.id, event.target.checked)}
                      >
                        {item.name}
                        <Text type="secondary" style={{ marginLeft: 4, fontSize: 12 }}>
                          {item.code}
                        </Text>
                      </Checkbox>
                    ))}
                  </Space>
                </Card>
              );
            })}
          </div>
        )}
      </Modal>
    </div>
  );
}
