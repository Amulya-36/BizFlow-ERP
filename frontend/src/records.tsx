import {useState, type ReactNode} from 'react';
import {useOutletContext} from 'react-router-dom';
import {Pencil, Plus, Search, Trash2} from 'lucide-react';
import {api, message, money, type Customer, type Product, type Profile, type Staff} from './api';
import {Editor, Heading, Modal, Notice, Table, useRecords, type Field} from './ui';

const productFields: Field[] = [
  {name:'name', label:'Product name', maxLength:150}, {name:'sku', label:'SKU', maxLength:50},
  {name:'unitPrice', label:'Unit price (INR)', type:'number', min:0, step:'0.01'},
  {name:'taxRate', label:'GST (%)', type:'number', min:0, max:100, step:'0.01', initial:18},
  {name:'stockQuantity', label:'Stock quantity', type:'number', min:0, max:2147483647},
  {name:'lowStockThreshold', label:'Low stock threshold', type:'number', min:0, max:2147483647, initial:5},
];
const customerFields: Field[] = [
  {name:'name',label:'Customer name',maxLength:150}, {name:'email',label:'Email',type:'email',required:false,maxLength:254},
  {name:'phone',label:'Phone',type:'tel',required:false,maxLength:30}, {name:'gstNumber',label:'GSTIN',required:false,maxLength:15},
  {name:'billingAddress',label:'Billing address',required:false,maxLength:255},
];

function Directory<T extends {id: number; name: string}>({path, title, noun, description, fields, headings, columns, match}:
  {path: string; title: string; noun: string; description: string; fields: Field[]; headings: string[];
    columns: (record: T) => ReactNode[]; match: (record: T, search: string) => boolean}) {
  const {role} = useOutletContext<Profile>();
  const {data, error, refresh} = useRecords<T[]>(path);
  const [search, setSearch] = useState('');
  const [editing, setEditing] = useState<T | 'new'>();
  const [deleting, setDeleting] = useState<T>();
  const [busy, setBusy] = useState(false);
  const [removeError, setRemoveError] = useState('');
  async function remove() {
    if (!deleting) return;
    setBusy(true);
    setRemoveError('');
    try {await api.delete(path + '/' + deleting.id); setDeleting(undefined); refresh();}
    catch (error) {setRemoveError(message(error));}
    finally {setBusy(false);}
  }
  return <>
    <Heading title={title} description={description} actions={<button className="primary" onClick={() => setEditing('new')}><Plus size={17}/> Add {noun}</button>}/>
    <Notice text={error}/>
    <div className="toolbar"><label className="search"><Search size={17}/><input aria-label={'Search ' + title.toLowerCase()}
      placeholder={'Search ' + title.toLowerCase() + '…'} value={search} onChange={e => setSearch(e.target.value)}/></label></div>
    <Table headings={[...headings, 'Actions']} loading={!data && !error}
      rows={(data ?? []).filter(record => match(record, search.trim().toLowerCase())).map(record => [...columns(record),
        <div className="row-actions"><button className="icon" aria-label={'Edit ' + record.name} onClick={() => setEditing(record)}><Pencil size={16}/></button>
          {role === 'ADMIN' && <button className="icon danger" aria-label={'Delete ' + record.name} onClick={() => {setRemoveError('');setDeleting(record);}}><Trash2 size={16}/></button>}</div>])}/>
    {editing && <Editor title={(editing === 'new' ? 'Add ' : 'Edit ') + noun} close={() => setEditing(undefined)}
      fields={fields.map(field => ({...field, initial: editing === 'new' ? field.initial : (editing as unknown as Record<string, string | number>)[field.name] ?? ''}))}
      save={async body => {
        if (editing === 'new') await api.post(path, body);
        else await api.put(path + '/' + editing.id, body);
        refresh();
      }}/>}
    {deleting && <Modal title={'Delete ' + noun} close={() => setDeleting(undefined)} busy={busy}>
      <Notice text={removeError}/><p>Delete <strong>{deleting.name}</strong>?</p><div className="dialog-actions">
        <button className="secondary" onClick={() => setDeleting(undefined)} disabled={busy}>Cancel</button>
        <button className="destructive" onClick={remove} disabled={busy}>{busy ? 'Deleting…' : 'Delete'}</button>
      </div></Modal>}
  </>;
}
export function Inventory() {
  return <Directory<Product> path="/api/products" title="Inventory" noun="product" description="Manage your products, prices, and stock levels."
    fields={productFields} headings={['Product', 'SKU', 'Unit price', 'GST', 'Stock', 'Threshold']}
    match={(p, search) => (p.name + ' ' + p.sku).toLowerCase().includes(search)}
    columns={p => [<strong>{p.name}</strong>, p.sku, money(p.unitPrice), p.taxRate + '%',
      p.stockQuantity <= p.lowStockThreshold ? <span className="badge red">{p.stockQuantity} · Low stock</span> : p.stockQuantity, p.lowStockThreshold]}/>;
}
export function Customers() {
  return <Directory<Customer> path="/api/customers" title="Customers" noun="customer" description="Manage customer contacts and GST billing details."
    fields={customerFields} headings={['Customer', 'Email', 'Phone', 'GSTIN', 'Billing address']}
    match={(c, search) => [c.name, c.email, c.gstNumber].join(' ').toLowerCase().includes(search)}
    columns={c => [<strong>{c.name}</strong>, c.email || '—', c.phone || '—', c.gstNumber || '—', c.billingAddress || '—']}/>;
}
const staffFields: Field[] = [
  {name:'name',label:'Full name',maxLength:150}, {name:'email',label:'Email',type:'email',maxLength:254},
  {name:'password',label:'Temporary password',type:'password',maxLength:72}, {name:'role',label:'Role',options:['STAFF','ADMIN']},
];
export function StaffPage() {
  const {data, error, refresh} = useRecords<Staff[]>('/api/staff');
  const [adding, setAdding] = useState(false);
  const [busy, setBusy] = useState<number>();
  const [actionError, setActionError] = useState('');
  async function toggle(id: number) {
    setBusy(id);
    setActionError('');
    try {await api.patch('/api/staff/' + id + '/toggle-status'); refresh();}
    catch (error) {setActionError(message(error));}
    finally {setBusy(undefined);}
  }
  return <>
    <Heading title="Staff" description="Manage access to your business workspace."
      actions={<button className="primary" onClick={() => setAdding(true)}><Plus size={17}/> Add staff</button>}/>
    <Notice text={actionError || error}/>
    <Table headings={['Name','Email','Role','Account access']} loading={!data && !error}
      rows={(data ?? []).map(person => [<strong>{person.name}</strong>, person.email, <span className="badge blue">{person.role}</span>,
        <button className="switch-button" role="switch" aria-checked={person.active} aria-label={'Account access for ' + person.name}
          disabled={busy !== undefined} onClick={() => toggle(person.id)}><span className="switch-track"/>{person.active ? 'Active' : 'Inactive'}</button>])}/>
    {adding && <Editor title="Add staff" fields={staffFields} close={() => setAdding(false)} save={async body => {await api.post('/api/staff',body);refresh();}}/>}
  </>;
}
