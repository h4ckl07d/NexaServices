import type { ReactNode } from 'react'
import { EmptyState } from '../feedback/EmptyState'

export interface Column<T> {
  key: string
  header: string
  render: (row: T) => ReactNode
  align?: 'left' | 'right'
}

interface DataTableProps<T> {
  rows: T[]
  columns: Column<T>[]
  getRowKey: (row: T) => string
  emptyTitle?: string
  emptyDescription?: string
}

export function DataTable<T>({ rows, columns, getRowKey, emptyTitle, emptyDescription }: DataTableProps<T>) {
  if (rows.length === 0) {
    return <EmptyState title={emptyTitle ?? 'Nothing to show yet'} description={emptyDescription ?? 'New items will appear here.'} />
  }
  return (
    <div className="table-wrap">
      <table className="data-table">
        <thead><tr>{columns.map((column) => <th key={column.key} className={`text-${column.align ?? 'left'}`}>{column.header}</th>)}</tr></thead>
        <tbody>{rows.map((row) => <tr key={getRowKey(row)}>
          {columns.map((column) => <td key={column.key} className={`text-${column.align ?? 'left'}`}>{column.render(row)}</td>)}
        </tr>)}</tbody>
      </table>
    </div>
  )
}
