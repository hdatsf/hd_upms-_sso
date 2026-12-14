import { TreeSelect } from 'antd';
import type { CSSProperties } from 'react';
import type { Id } from '../types/api';
import type { DeptNode } from '../types/system';

interface DeptTreeSelectProps {
  tree: DeptNode[];
  value?: Id;
  onChange?: (value?: Id) => void;
  placeholder?: string;
  disabled?: boolean;
  excludeId?: Id;
  style?: CSSProperties;
}

interface TreeOption {
  value: Id;
  title: string;
  children?: TreeOption[];
}

export function toDeptTreeData(nodes: DeptNode[], excludeId?: Id): TreeOption[] {
  return nodes
    .filter((node) => node.id !== excludeId)
    .map((node) => {
      const children = toDeptTreeData(node.children ?? [], excludeId);
      return {
        value: node.id,
        title: node.deptName,
        children: children.length > 0 ? children : undefined,
      };
    });
}

export default function DeptTreeSelect({
  tree,
  value,
  onChange,
  placeholder = '请选择部门',
  disabled,
  excludeId,
  style,
}: DeptTreeSelectProps) {
  return (
    <TreeSelect
      value={value}
      onChange={(next) => onChange?.(next as Id | undefined)}
      treeData={toDeptTreeData(tree, excludeId)}
      placeholder={placeholder}
      allowClear
      showSearch
      treeNodeFilterProp="title"
      disabled={disabled}
      style={{ width: '100%', ...style }}
    />
  );
}
