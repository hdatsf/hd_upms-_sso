import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Alert,
  App as AntdApp,
  AutoComplete,
  Button,
  Card,
  Form,
  Input,
  InputNumber,
  Modal,
  Popconfirm,
  Radio,
  Space,
  Table,
  Tag,
  TreeSelect,
  Typography,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import type { Key } from 'react';
import { PlusOutlined, ReloadOutlined } from '@ant-design/icons';
import { menuApi } from '../../api/menu';
import { permissionApi } from '../../api/permission';
import { usePermission } from '../../auth/usePermission';
import { PERM } from '../../constants/permissions';
import type { MenuNode, MenuPayload, MenuType, PermissionOption } from '../../types/system';
import { errorMessage } from '../../utils/error';
import { displayText } from '../../utils/format';

const { Text } = Typography;

interface MenuFormValues {
  parentId?: string;
  menuName: string;
  menuType: MenuType;
  path?: string;
  component?: string;
  perms?: string;
  icon?: string;
  sort?: number;
}

interface TreeSelectOption {
  value: string;
  title: string;
  children?: TreeSelectOption[];
}

const TYPE_META: Record<MenuType, { label: string; color: string }> = {
  M: { label: '目录', color: 'blue' },
  C: { label: '菜单', color: 'green' },
  F: { label: '按钮', color: 'orange' },
};

function collectIds(nodes: MenuNode[]): string[] {
  return nodes.flatMap((node) => [node.id, ...collectIds(node.children ?? [])]);
}

function excludeSubtree(nodes: MenuNode[], id: string): MenuNode[] {
  return nodes
    .filter((node) => node.id !== id)
    .map((node) => ({
      ...node,
      children: node.children ? excludeSubtree(node.children, id) : [],
    }));
}

function toOptions(nodes: MenuNode[], allowed: MenuType[]): TreeSelectOption[] {
  const options: TreeSelectOption[] = [];
  for (const node of nodes) {
    const children = toOptions(node.children ?? [], allowed);
    if (allowed.includes(node.menuType)) {
      options.push({
        value: node.id,
        title: node.menuName,
        children: children.length > 0 ? children : undefined,
      });
    } else {
      // 保留可选项的祖先层级：父级类型不匹配时把匹配的后代提升到当前层。
      options.push(...children);
    }
  }
  return options;
}

export default function MenuPage() {
  const { message } = AntdApp.useApp();
  const { hasPerm, hasAny } = usePermission();

  const [tree, setTree] = useState<MenuNode[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [expandedRowKeys, setExpandedRowKeys] = useState<Key[]>([]);

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<MenuNode | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [form] = Form.useForm<MenuFormValues>();
  const menuType = Form.useWatch('menuType', form) ?? 'M';
  const watchedParentId = Form.useWatch('parentId', form);

  const [permissionOptions, setPermissionOptions] = useState<PermissionOption[]>([]);
  const canLoadPermissions = hasPerm(PERM.permission.list);

  const canOperate = hasAny(PERM.menu.add, PERM.menu.edit, PERM.menu.remove);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await menuApi.tree();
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

  useEffect(() => {
    if (!canLoadPermissions) return;
    permissionApi
      .list()
      .then(setPermissionOptions)
      .catch(() => setPermissionOptions([]));
  }, [canLoadPermissions]);

  const parentOptions = useMemo<TreeSelectOption[]>(() => {
    const base = editing ? excludeSubtree(tree, editing.id) : tree;
    if (menuType === 'M') {
      return [{ value: '0', title: '根目录' }, ...toOptions(base, ['M'])];
    }
    if (menuType === 'C') {
      return toOptions(base, ['M']);
    }
    return toOptions(base, ['C']);
  }, [tree, editing, menuType]);

  const permsOptions = useMemo(() => {
    const filtered = watchedParentId
      ? permissionOptions.filter((permission) => permission.menuId === watchedParentId)
      : permissionOptions;
    return filtered.map((permission) => ({
      value: permission.code,
      label: `${permission.code}（${permission.name}）`,
    }));
  }, [permissionOptions, watchedParentId]);

  const [createDefaults, setCreateDefaults] = useState<{ parentId: string; menuType: MenuType }>({
    parentId: '0',
    menuType: 'M',
  });

  const openCreate = (parent?: MenuNode) => {
    setEditing(null);
    setCreateDefaults({
      parentId: parent ? parent.id : '0',
      menuType: parent ? (parent.menuType === 'M' ? 'C' : 'F') : 'M',
    });
    setModalOpen(true);
  };

  const openEdit = (record: MenuNode) => {
    setEditing(record);
    setModalOpen(true);
  };

  useEffect(() => {
    if (!modalOpen) return;
    form.resetFields();
    if (editing) {
      form.setFieldsValue({
        parentId: editing.parentId,
        menuName: editing.menuName,
        menuType: editing.menuType,
        path: editing.path ?? undefined,
        component: editing.component ?? undefined,
        perms: editing.perms ?? undefined,
        icon: editing.icon ?? undefined,
        sort: editing.sort ?? undefined,
      });
    } else {
      form.setFieldsValue({
        parentId: createDefaults.parentId,
        menuType: createDefaults.menuType,
        sort: 1,
      });
    }
  }, [modalOpen, editing, createDefaults, form]);

  const handleTypeChange = (nextType: MenuType) => {
    form.setFieldsValue({
      parentId: nextType === 'M' ? '0' : undefined,
      path: undefined,
      component: undefined,
      perms: undefined,
    });
  };

  const submitForm = async () => {
    let values: MenuFormValues;
    try {
      values = await form.validateFields();
    } catch {
      return;
    }
    const payload: MenuPayload = {
      parentId: values.parentId ?? '0',
      menuName: values.menuName.trim(),
      menuType: values.menuType,
      path: values.menuType === 'F' ? undefined : values.path?.trim(),
      component: values.menuType === 'C' ? values.component?.trim() : undefined,
      perms: values.menuType === 'F' ? values.perms?.trim() : undefined,
      icon: values.icon?.trim() || undefined,
      sort: values.sort ?? 0,
    };
    setSubmitting(true);
    try {
      if (editing) {
        await menuApi.update(editing.id, payload);
        message.success('菜单已更新');
      } else {
        await menuApi.create(payload);
        message.success('菜单已创建');
      }
      setModalOpen(false);
      await load();
    } catch (submitError) {
      message.error(errorMessage(submitError));
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async (record: MenuNode) => {
    try {
      await menuApi.remove(record.id);
      message.success('菜单已删除');
      await load();
    } catch (deleteError) {
      message.error(errorMessage(deleteError));
    }
  };

  const columns: ColumnsType<MenuNode> = [
    { title: '菜单名称', dataIndex: 'menuName', width: 200, fixed: 'left' },
    {
      title: '类型',
      dataIndex: 'menuType',
      width: 90,
      render: (type: MenuType) => <Tag color={TYPE_META[type].color}>{TYPE_META[type].label}</Tag>,
    },
    { title: '路由路径', dataIndex: 'path', width: 180, render: (value?: string) => displayText(value) },
    { title: '组件', dataIndex: 'component', width: 160, render: (value?: string) => displayText(value) },
    {
      title: '权限码',
      dataIndex: 'perms',
      width: 200,
      render: (value?: string) =>
        value ? <Text code>{value}</Text> : <Text type="secondary">-</Text>,
    },
    { title: '图标', dataIndex: 'icon', width: 130, render: (value?: string) => displayText(value) },
    { title: '排序', dataIndex: 'sort', width: 80, render: (value?: number) => value ?? '-' },
  ];

  if (canOperate) {
    columns.push({
      title: '操作',
      key: 'actions',
      width: 220,
      fixed: 'right',
      render: (_, record) => (
        <Space size={0} wrap>
          {hasPerm(PERM.menu.add) && record.menuType !== 'F' && (
            <Button type="link" size="small" onClick={() => openCreate(record)}>
              新增子级
            </Button>
          )}
          {hasPerm(PERM.menu.edit) && (
            <Button type="link" size="small" onClick={() => openEdit(record)}>
              编辑
            </Button>
          )}
          {hasPerm(PERM.menu.remove) && (
            <Popconfirm
              title="删除菜单"
              description={`确认删除「${record.menuName}」？`}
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

  const parentRequired = menuType !== 'M';

  return (
    <div className="page-stack">
      <Card variant="borderless">
        <Space>
          <Button icon={<ReloadOutlined />} onClick={() => void load()}>
            刷新
          </Button>
          {hasPerm(PERM.menu.add) && (
            <Button type="primary" icon={<PlusOutlined />} onClick={() => openCreate()}>
              新增根目录
            </Button>
          )}
          <Text type="secondary">目录 M → 菜单 C → 按钮 F；按钮权限码必须属于父级菜单。</Text>
        </Space>
      </Card>

      {error && (
        <Alert
          type="error"
          showIcon
          message="菜单树加载失败"
          description={error}
          action={
            <Button size="small" danger onClick={() => void load()}>
              重试
            </Button>
          }
        />
      )}

      <Card variant="borderless">
        <Table<MenuNode>
          rowKey="id"
          columns={columns}
          dataSource={tree}
          loading={loading}
          pagination={false}
          scroll={{ x: 1200 }}
          expandable={{
            expandedRowKeys,
            onExpandedRowsChange: (keys) => setExpandedRowKeys([...keys]),
          }}
        />
      </Card>

      <Modal
        title={editing ? '编辑菜单' : '新增菜单'}
        open={modalOpen}
        onCancel={() => setModalOpen(false)}
        onOk={() => void submitForm()}
        confirmLoading={submitting}
        okText="保存"
        cancelText="取消"
        width={620}
      >
        <Form<MenuFormValues> form={form} layout="vertical">
          <Form.Item name="menuType" label="菜单类型" rules={[{ required: true, message: '请选择菜单类型' }]}>
            <Radio.Group
              onChange={(event) => handleTypeChange(event.target.value as MenuType)}
              options={[
                { value: 'M', label: '目录 M' },
                { value: 'C', label: '菜单 C' },
                { value: 'F', label: '按钮 F' },
              ]}
            />
          </Form.Item>
          <Form.Item
            name="parentId"
            label="父级"
            rules={parentRequired ? [{ required: true, message: '请选择父级' }] : []}
            extra={menuType === 'M' ? '目录可挂在根目录或目录下' : menuType === 'C' ? '菜单必须挂在目录下' : '按钮必须挂在菜单下'}
          >
            <TreeSelect
              treeData={parentOptions}
              placeholder="请选择父级"
              allowClear={menuType === 'M'}
              showSearch
              treeNodeFilterProp="title"
            />
          </Form.Item>
          <Form.Item
            name="menuName"
            label="菜单名称"
            rules={[
              { required: true, message: '请输入菜单名称' },
              { max: 50, message: '菜单名称长度不能超过 50' },
            ]}
          >
            <Input placeholder="请输入菜单名称" />
          </Form.Item>
          {menuType !== 'F' && (
            <Form.Item
              name="path"
              label="路由路径"
              rules={[
                { required: true, message: '请输入路由路径' },
                { pattern: /^\//, message: '路由路径必须以 / 开头' },
                { max: 200, message: '路由路径长度不能超过 200' },
              ]}
            >
              <Input placeholder="如 /system/user" />
            </Form.Item>
          )}
          {menuType === 'C' && (
            <Form.Item
              name="component"
              label="组件路径"
              rules={[
                { required: true, message: '请输入组件路径' },
                { max: 200, message: '组件路径长度不能超过 200' },
              ]}
            >
              <Input placeholder="如 system/user（相对 pages 目录）" />
            </Form.Item>
          )}
          {menuType === 'F' && (
            <Form.Item
              name="perms"
              label="权限码"
              rules={[
                { required: true, message: '请输入或选择权限码' },
                { max: 100, message: '权限码长度不能超过 100' },
              ]}
              extra={canLoadPermissions ? '仅可选择父级菜单下的权限码，也可手动输入' : '请输入权限码'}
            >
              <AutoComplete
                options={permsOptions}
                placeholder="如 system:user:add"
                filterOption={(input, option) =>
                  String(option?.value ?? '').toLowerCase().includes(input.toLowerCase())
                }
              />
            </Form.Item>
          )}
          <Form.Item name="icon" label="图标" rules={[{ max: 100, message: '图标长度不能超过 100' }]}>
            <Input placeholder="如 user / team / setting（可选）" />
          </Form.Item>
          <Form.Item name="sort" label="排序" rules={[{ type: 'number', min: 0, message: '排序不能为负数' }]}>
            <InputNumber min={0} style={{ width: '100%' }} placeholder="数字越小越靠前" />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
}
