import { ref } from 'vue'

/** 主题值：浅色或深色 */
export type Theme = 'light' | 'dark'

/** 当前主题，模块级单例 */
const theme = ref<Theme>('light')

/**
 * 把主题写到 html 根节点，供 CSS 变量切换
 * @param value 主题值
 */
function apply(value: Theme): void {
  document.documentElement.dataset.theme = value
}

/** 应用已保存的主题，默认浅色 */
export function initTheme(): void {
  const saved = localStorage.getItem('theme')
  theme.value = saved === 'dark' ? 'dark' : 'light'
  apply(theme.value)
}

/** 在浅色与深色之间切换并持久化 */
export function toggleTheme(): void {
  theme.value = theme.value === 'dark' ? 'light' : 'dark'
  localStorage.setItem('theme', theme.value)
  apply(theme.value)
}

/**
 * 主题状态与切换方法
 * @returns 当前主题与切换函数
 */
export function useTheme() {
  return { theme, toggleTheme }
}
