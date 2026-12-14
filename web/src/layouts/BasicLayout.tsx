import { useEffect, useMemo, useState, type ReactNode } from 'react';
import {
  App as AntdApp,
  Avatar,
  Breadcrumb,
  Dropdown,
  Layout,
  Menu,
  Space,
  Typography,
  theme,
  type MenuProps,
} from 'antd';
import {
  ApartmentOutlined,
  DashboardOutlined,
  KeyOutlined,
  LogoutOutlined,
  MenuFoldOutlined,
  MenuOutlined,
  MenuUnfoldOutlined,
  SafetyCertificateOutlined,
  SettingOutlined,
  TeamOutlined,
  UserOutlined,
} from '@ant-design/icons';
import { Link, Outlet, useLocation, useNavigate } from '@umijs/max';
import { useAuth } from '../auth/AuthContext';
import { routeManifest } from '../routes/pageMap';
import type { MenuNode } from '../types/system';
import { findMenuChain } from '../utils/menu';

const { Header, Sider, Content, Footer } = Layout;
const { Text } = Typography;

type MenuItems = NonNullable<MenuProps['items']>;

const ICONS: Record<string, ReactNode> = {
  dashboard: <DashboardOutlined />,
  setting: <SettingOutlined />,
  user: <UserOutlined />,
  team: <TeamOutlined />,
  menu: <MenuOutlined />,
  apartment: <ApartmentOutlined />,
  'safety-certificate': <SafetyCertificateOutlined />,
  key: <KeyOutlined />,
};

function iconOf(name?: string | null): ReactNode | undefined {
  return name ? ICONS[name] : undefined;
}

function buildMenuItems(nodes: MenuNode[]): MenuItems {
  const items: MenuItems = [];
  for (const node of nodes) {
    if (node.menuType === 'F') continue;
    if (node.menuType === 'M') {
      const children = buildMenuItems(node.children ?? []);
      if (children.length === 0) continue;
      items.push({
        key: `group-${node.id}`,
        icon: iconOf(node.icon),
        label: node.menuName,
        children,
      });
    } else if (node.path) {
      items.push({
        key: node.path,
        icon: iconOf(node.icon),
        label: node.menuName,
      });
    }
  }
  return items;
}

export default function BasicLayout() {
  const [collapsed, setCollapsed] = useState(false);
  const [openKeys, setOpenKeys] = useState<string[]>([]);
  const navigate = useNavigate();
  const location = useLocation();
  const { message } = AntdApp.useApp();
  const { token: themeToken } = theme.useToken();
  const { user, menus, logout } = useAuth();

  const menuItems = useMemo<MenuItems>(
    () => [
      { key: '/dashboard', icon: <DashboardOutlined />, label: '仪表盘' },
      ...buildMenuItems(menus),
    ],
    [menus],
  );

  useEffect(() => {
    const chain = findMenuChain(menus, location.pathname);
    const groupKeys = chain.filter((node) => node.menuType === 'M').map((node) => `group-${node.id}`);
    if (groupKeys.length > 0) {
      setOpenKeys((prev) => Array.from(new Set([...prev, ...groupKeys])));
    }
  }, [menus, location.pathname]);

  const chain = findMenuChain(menus, location.pathname);
  const tail =
    location.pathname === '/dashboard'
      ? ['仪表盘']
      : location.pathname === '/403'
        ? ['无权访问']
        : chain.length > 0
          ? chain.map((node) => node.menuName)
          : routeManifest[location.pathname]
            ? ['无权访问']
            : ['页面不存在'];

  const breadcrumbItems = [
    { title: <Link to="/dashboard">首页</Link> },
    ...tail.map((name) => ({ title: name })),
  ];

  const handleLogout = async () => {
    await logout();
    message.success('已退出登录');
    navigate('/login', { replace: true });
  };

  const userMenu: MenuProps = {
    items: [{ key: 'logout', icon: <LogoutOutlined />, label: '退出登录' }],
    onClick: ({ key }) => {
      if (key === 'logout') {
        void handleLogout();
      }
    },
  };

  return (
    <Layout style={{ minHeight: '100vh' }}>
      <Sider collapsible collapsed={collapsed} trigger={null} width={220}>
        <div className="app-logo">
          <span className="app-logo-mark">U</span>
          {!collapsed && <span className="app-logo-text">UPMS 管理台</span>}
        </div>
        <Menu
          theme="dark"
          mode="inline"
          selectedKeys={[location.pathname]}
          openKeys={openKeys}
          onOpenChange={(keys) => setOpenKeys(keys)}
          items={menuItems}
          onClick={({ key }) => {
            if (key.startsWith('/')) {
              navigate(key);
            }
          }}
        />
      </Sider>
      <Layout>
        <Header
          className="app-header"
          style={{
            background: themeToken.colorBgContainer,
            borderBottom: `1px solid ${themeToken.colorBorderSecondary}`,
          }}
        >
          <Space size="middle">
            <span
              role="button"
              tabIndex={0}
              className="collapse-trigger"
              aria-label={collapsed ? '展开菜单' : '折叠菜单'}
              onClick={() => setCollapsed((value) => !value)}
              onKeyDown={(event) => {
                if (event.key === 'Enter' || event.key === ' ') {
                  setCollapsed((value) => !value);
                }
              }}
            >
              {collapsed ? <MenuUnfoldOutlined /> : <MenuFoldOutlined />}
            </span>
            <Breadcrumb items={breadcrumbItems} />
          </Space>
          <Dropdown trigger={['click']} menu={userMenu}>
            <Space className="user-trigger">
              <Avatar size="small" icon={<UserOutlined />} />
              <Text>{user?.nickname || user?.username || '用户'}</Text>
            </Space>
          </Dropdown>
        </Header>
        <Content className="app-content">
          <Outlet />
        </Content>
        <Footer className="app-footer">
          UPMS 用户权限管理系统 · React 18 + Ant Design 5
        </Footer>
      </Layout>
    </Layout>
  );
}
