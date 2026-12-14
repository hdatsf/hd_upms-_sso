import type { MenuNode } from '../types/system';

export function findMenuChain(nodes: MenuNode[], path: string): MenuNode[] {
  for (const node of nodes) {
    if (node.menuType === 'C' && node.path === path) {
      return [node];
    }
    const childChain = findMenuChain(node.children ?? [], path);
    if (childChain.length > 0) {
      return [node, ...childChain];
    }
  }
  return [];
}

export function findMenuByPath(nodes: MenuNode[], path: string): MenuNode | undefined {
  const chain = findMenuChain(nodes, path);
  return chain.length > 0 ? chain[chain.length - 1] : undefined;
}

export function collectMenuIds(nodes: MenuNode[]): string[] {
  return nodes.flatMap((node) => [node.id, ...collectMenuIds(node.children ?? [])]);
}

export function firstAccessiblePath(nodes: MenuNode[]): string | undefined {
  for (const node of nodes) {
    if (node.menuType === 'C' && node.path) {
      return node.path;
    }
    const childPath = firstAccessiblePath(node.children ?? []);
    if (childPath) {
      return childPath;
    }
  }
  return undefined;
}
