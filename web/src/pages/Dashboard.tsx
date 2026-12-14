import type { ReactNode } from 'react';
import { Alert, Card, Col, Row, Space, Statistic, Tag, Typography } from 'antd';
import {
  ApartmentOutlined,
  KeyOutlined,
  LockOutlined,
  SafetyCertificateOutlined,
  TeamOutlined,
  UserOutlined,
} from '@ant-design/icons';
import { Link } from '@umijs/max';
import { useAuth } from '../auth/AuthContext';
import { usePermission } from '../auth/usePermission';
import { PERM } from '../constants/permissions';
import type { MenuNode } from '../types/system';

const { Title, Paragraph, Text } = Typography;

interface QuickLink {
  path: string;
  title: string;
  description: string;
  icon: ReactNode;
  permission: string;
}

const QUICK_LINKS: QuickLink[] = [
  {
    path: '/system/user',
    title: '用户管理',
    description: '用户 CRUD、启停、重置密码与分配角色',
    icon: <UserOutlined />,
    permission: PERM.user.list,
  },
  {
    path: '/system/role',
    title: '角色管理',
    description: '角色 CRUD、启停与菜单/权限分配',
    icon: <TeamOutlined />,
    permission: PERM.role.list,
  },
  {
    path: '/system/menu',
    title: '菜单管理',
    description: 'M/C/F 菜单树维护',
    icon: <SafetyCertificateOutlined />,
    permission: PERM.menu.list,
  },
  {
    path: '/system/dept',
    title: '部门管理',
    description: '部门树维护与删除约束',
    icon: <ApartmentOutlined />,
    permission: PERM.dept.list,
  },
  {
    path: '/system/permission',
    title: '权限管理',
    description: '权限码维护与所属菜单归属',
    icon: <KeyOutlined />,
    permission: PERM.permission.list,
  },
];

function countMenus(nodes: MenuNode[]): number {
  return nodes.reduce((total, node) => total + 1 + countMenus(node.children ?? []), 0);
}

export default function Dashboard() {
  const { user, menus, menusError, permissions, reload } = useAuth();
  const { hasPerm } = usePermission();

  const visibleLinks = QUICK_LINKS.filter((link) => hasPerm(link.permission));

  return (
    <div className="page-stack">
      <Card variant="borderless">
        <Title level={4} style={{ marginTop: 0 }}>
          你好，{user?.nickname || user?.username || '用户'}
        </Title>
        <Paragraph type="secondary" style={{ marginBottom: 12 }}>
          欢迎使用 UPMS 用户权限管理系统。左侧菜单按你的角色权限动态生成，无权限的入口不会展示。
        </Paragraph>
        <Space size={[8, 8]} wrap>
          <Tag color="blue">部门：{user?.deptName || '-'}</Tag>
          {(user?.roles ?? []).map((role) => (
            <Tag color="purple" key={role.id}>
              {role.roleName}（{role.roleCode}）
            </Tag>
          ))}
          {(!user?.roles || user.roles.length === 0) && <Tag>未分配角色</Tag>}
        </Space>
      </Card>

      {menusError && (
        <Alert
          type="warning"
          showIcon
          message="菜单加载失败"
          description={menusError}
          action={
            <a onClick={() => void reload()} role="button">
              重试
            </a>
          }
        />
      )}

      <Row gutter={[16, 16]}>
        <Col xs={24} sm={8}>
          <Card variant="borderless">
            <Statistic title="我的角色" value={user?.roles?.length ?? 0} suffix="个" prefix={<TeamOutlined />} />
          </Card>
        </Col>
        <Col xs={24} sm={8}>
          <Card variant="borderless">
            <Statistic title="我的权限码" value={permissions.length} suffix="项" prefix={<LockOutlined />} />
          </Card>
        </Col>
        <Col xs={24} sm={8}>
          <Card variant="borderless">
            <Statistic title="可见菜单" value={countMenus(menus)} suffix="个" prefix={<SafetyCertificateOutlined />} />
          </Card>
        </Col>
      </Row>

      <Card variant="borderless" title="快捷入口">
        {visibleLinks.length === 0 ? (
          <Text type="secondary">当前账号没有可访问的系统管理页面。</Text>
        ) : (
          <Row gutter={[16, 16]}>
            {visibleLinks.map((link) => (
              <Col xs={24} md={12} xl={8} key={link.path}>
                <Link to={link.path}>
                  <Card size="small" hoverable className="quick-link-card">
                    <Space align="start">
                      <span className="quick-link-icon">{link.icon}</span>
                      <span>
                        <Text strong>{link.title}</Text>
                        <div>
                          <Text type="secondary" style={{ fontSize: 12 }}>
                            {link.description}
                          </Text>
                        </div>
                      </span>
                    </Space>
                  </Card>
                </Link>
              </Col>
            ))}
          </Row>
        )}
      </Card>
    </div>
  );
}
