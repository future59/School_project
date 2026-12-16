// One source of truth for how each application status looks in the UI.
export const STATUS_META = {
  PENDING_FIRST: { label: 'Pending first review', type: 'warning' },
  PENDING_SECOND: { label: 'Pending second review', type: 'warning' },
  APPROVED: { label: 'Approved', type: 'success' },
  REJECTED: { label: 'Rejected', type: 'danger' },
  RETURNED: { label: 'Returned', type: 'info' },
}

export const statusMeta = (s) => STATUS_META[s] || { label: s, type: '' }
