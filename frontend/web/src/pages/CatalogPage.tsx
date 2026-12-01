import React, { useMemo, useState } from 'react';
import { Package, Pencil } from 'lucide-react';
import { useScope } from '../auth/AuthContext';
import { mockApi } from '../mocks/mockApi';
import { useMockQuery } from '../hooks/useMockQuery';
import { useRun } from '../hooks/useRun';
import { can } from '../config/permissions';
import { money } from '../utils/format';
import type { Product } from '../types/farmalink';
import { Alert, Badge, Button, Card, EmptyState, ErrorState, Field, PageHeader, SearchBox, TableSkeleton } from '../components/ui/Primitives';
import { Modal } from '../components/ui/Modal';

export const CatalogPage: React.FC = () => {
  const { scope } = useScope();
  const { run, busy } = useRun();
  const canManage = can(scope.role, 'catalog.manage');
  const [search, setSearch] = useState('');
  const [cat, setCat] = useState('ALL');
  const [edit, setEdit] = useState<{ p: Product; price: string; stock: string; active: boolean } | null>(null);
  const q = useMockQuery(() => mockApi.products(scope), [scope.tenantId, scope.role]);
  const cats = useMemo(() => Array.from(new Set((q.data ?? []).map((p) => p.category))).sort(), [q.data]);
  const rows = (q.data ?? []).filter((p) => (cat === 'ALL' || p.category === cat) && (!search.trim() || `${p.name} ${p.sku}`.toLowerCase().includes(search.trim().toLowerCase())));
  const low = (q.data ?? []).filter((p) => p.active && p.stock <= 8);

  return (
    <>
      <PageHeader title="Catalog & Inventory" subtitle="Products available for purchases under an agreement, including pharmacy pricing and inventory." source="mock" />
      {low.length > 0 && <Alert tone="warn" title={`${low.length} product(s) with low stock`}>{low.map((p) => `${p.name} (${p.stock})`).join(' · ')}</Alert>}
      <Card flush>
        <div className="fl-toolbar">
          <SearchBox value={search} onChange={setSearch} placeholder="Search product or SKU" />
          <select className="fl-select" style={{ width: 200 }} value={cat} onChange={(e) => setCat(e.target.value)} aria-label="Category"><option value="ALL">All categories</option>{cats.map((c) => <option key={c}>{c}</option>)}</select>
        </div>
        {q.loading ? <TableSkeleton /> : q.error ? <div style={{ padding: 20 }}><ErrorState message={q.error} onRetry={q.refetch} /></div> : rows.length === 0 ? <EmptyState icon={<Package size={26} />} title="No products yet" message="No products match your search." /> : (
          <div className="fl-table-wrap"><table className="fl-table">
            <thead><tr><th>Product</th><th>Category</th><th className="num">Price</th><th className="num">Stock</th><th>Status</th>{canManage && <th />}</tr></thead>
            <tbody>{rows.map((p) => (
              <tr key={p.id}>
                <td><div className="fl-cell-main">{p.name}</div><div className="fl-cell-sub">{p.sku}{p.requiresPrescription && ' · Prescription required'}</div></td>
                <td>{p.category}</td><td className="num fl-strong">{money(p.price)}</td>
                <td className="num">{p.stock <= 8 ? <Badge tone="warn">{p.stock}</Badge> : p.stock}</td>
                <td><Badge tone={p.active ? 'ok' : 'neutral'}>{p.active ? 'Enabled' : 'Disabled'}</Badge></td>
                {canManage && <td><div className="fl-row-actions"><Button size="sm" variant="ghost" icon={<Pencil size={14} />} aria-label={`Edit ${p.name}`} onClick={() => setEdit({ p, price: String(p.price), stock: String(p.stock), active: p.active })} /></div></td>}
              </tr>))}
            </tbody>
          </table></div>
        )}
      </Card>
      {edit && (
        <Modal title={edit.p.name} subtitle={edit.p.sku} onClose={() => setEdit(null)} footer={<><Button variant="secondary" onClick={() => setEdit(null)}>Cancel</Button><Button type="submit" form="prod-form" loading={busy}>Save</Button></>}>
          <form id="prod-form" className="fl-form" onSubmit={async (e) => { e.preventDefault(); const r = await run(() => mockApi.saveProduct(scope, { id: edit.p.id, price: Number(edit.price), stock: Number(edit.stock), active: edit.active }), { title: 'Product actualizado' }); if (r.ok) setEdit(null); }}>
            <div className="fl-form-grid">
              <Field label="Price (USD)"><input className="fl-input" type="number" min="0.01" step="0.01" required value={edit.price} onChange={(e) => setEdit({ ...edit, price: e.target.value })} /></Field>
              <Field label="Stock (units)"><input className="fl-input" type="number" min="0" step="1" required value={edit.stock} onChange={(e) => setEdit({ ...edit, stock: e.target.value })} /></Field>
            </div>
            <label className="fl-checkbox"><input type="checkbox" checked={edit.active} onChange={(e) => setEdit({ ...edit, active: e.target.checked })} /><span>Enabled for purchases under an agreement</span></label>
          </form>
        </Modal>
      )}
    </>
  );
};
