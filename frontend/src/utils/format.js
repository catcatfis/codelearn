/**
 * 全局时间格式化工具函数
 */

/**
 * 格式化日期时间为中文友好格式
 * @param {string|Date} date - 日期字符串或 Date 对象
 * @param {string} fallback - 空值时的兜底文本
 * @returns {string} 如 "2026/7/3 18:51:40" 或 "暂无"
 */
export function formatDate(date, fallback = '暂无') {
  if (!date) return fallback
  try {
    const d = new Date(date)
    if (isNaN(d.getTime())) return fallback
    return d.toLocaleString('zh-CN', {
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit',
      hour12: false
    })
  } catch {
    return fallback
  }
}

/**
 * 格式化日期（不含时间）
 * @param {string|Date} date
 * @param {string} fallback
 * @returns {string} 如 "2026/07/03"
 */
export function formatDateShort(date, fallback = '暂无') {
  if (!date) return fallback
  try {
    const d = new Date(date)
    if (isNaN(d.getTime())) return fallback
    return d.toLocaleDateString('zh-CN', {
      year: 'numeric',
      month: '2-digit',
      day: '2-digit'
    })
  } catch {
    return fallback
  }
}

/**
 * 格式化时间（不含日期）
 * @param {string|Date} date
 * @param {string} fallback
 * @returns {string} 如 "18:51"
 */
export function formatTime(date, fallback = '暂无') {
  if (!date) return fallback
  try {
    const d = new Date(date)
    if (isNaN(d.getTime())) return fallback
    return d.toLocaleTimeString('zh-CN', {
      hour: '2-digit',
      minute: '2-digit',
      hour12: false
    })
  } catch {
    return fallback
  }
}

/**
 * 计算相对时间（如 "3天前"、"刚刚"）
 * @param {string|Date} date
 * @returns {string}
 */
export function timeAgo(date) {
  if (!date) return '暂无'
  try {
    const d = new Date(date)
    if (isNaN(d.getTime())) return '暂无'
    const now = Date.now()
    const diff = now - d.getTime()

    if (diff < 0) return '刚刚'
    if (diff < 60000) return '刚刚'
    if (diff < 3600000) return `${Math.floor(diff / 60000)}分钟前`
    if (diff < 86400000) return `${Math.floor(diff / 3600000)}小时前`
    if (diff < 2592000000) return `${Math.floor(diff / 86400000)}天前`
    return formatDateShort(date)
  } catch {
    return '暂无'
  }
}
