import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { DataTable, type Column } from './DataTable'

interface ExampleRow { id: string; name: string }
const columns: Column<ExampleRow>[] = [{ key: 'name', header: 'Name', render: (row) => row.name }]

describe('DataTable', () => {
  it('renders an empty state when there are no rows', () => {
    render(<DataTable rows={[]} columns={columns} getRowKey={(row) => row.id} emptyTitle="No users" emptyDescription="Invite a teammate to begin." />)
    expect(screen.getByText('No users')).toBeInTheDocument()
  })

  it('renders column headers and row content', () => {
    render(<DataTable rows={[{ id: '1', name: 'Amina' }]} columns={columns} getRowKey={(row) => row.id} />)
    expect(screen.getByRole('columnheader', { name: 'Name' })).toBeInTheDocument()
    expect(screen.getByRole('cell', { name: 'Amina' })).toBeInTheDocument()
  })
})
