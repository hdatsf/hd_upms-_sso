export const PERM = {
  user: {
    list: 'system:user:list',
    add: 'system:user:add',
    edit: 'system:user:edit',
    remove: 'system:user:remove',
    status: 'system:user:status',
    reset: 'system:user:reset',
    assign: 'system:user:assign',
  },
  role: {
    list: 'system:role:list',
    add: 'system:role:add',
    edit: 'system:role:edit',
    remove: 'system:role:remove',
    status: 'system:role:status',
    assign: 'system:role:assign',
  },
  menu: {
    list: 'system:menu:list',
    add: 'system:menu:add',
    edit: 'system:menu:edit',
    remove: 'system:menu:remove',
  },
  dept: {
    list: 'system:dept:list',
    add: 'system:dept:add',
    edit: 'system:dept:edit',
    remove: 'system:dept:remove',
  },
  permission: {
    list: 'system:permission:list',
    add: 'system:permission:add',
    edit: 'system:permission:edit',
    remove: 'system:permission:remove',
  },
} as const;
