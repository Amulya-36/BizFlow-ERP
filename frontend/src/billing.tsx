import {useId, useState, type FormEvent} from 'react';
import {Download, FilePlus2, Plus, Sparkles, Trash2, UploadCloud} from 'lucide-react';
import {api, dateLabel, message, money, today, type Customer, type Expense, type Invoice, type Product} from './api';
import {Editor, FieldLabel, Fields, Heading, Modal, Notice, Table, formValues, useRecords, type Field} from './ui';

type Line = {key: number; productId: number; quantity: number};

const quickCustomerFields: Field[] = [
  {name:'name', label:'Name', maxLength:150},
  {name:'phone', label:'Phone', type:'tel', maxLength:30},
  {name:'billingAddress', label:'Billing address', required:false, maxLength:255},
  {name:'gstNumber', label:'GSTIN', required:false, maxLength:15},
];

export function InvoiceBuilder({close, saved}: {close: () => void; saved: () => void}) {
  const invoiceFormId = useId();
  const customerFormId = useId();
  const customers = useRecords<Customer[]>('/api/customers');
  const products = useRecords<Product[]>('/api/products');
  const [customerId, setCustomerId] = useState(0);
  const [addedCustomers, setAddedCustomers] = useState<Customer[]>([]);
  const [addingCustomer, setAddingCustomer] = useState(false);
  const [savingCustomer, setSavingCustomer] = useState(false);
  const [customerError, setCustomerError] = useState('');
  const [lines, setLines] = useState<Line[]>([{key:0, productId:0, quantity:1}]);
  const [nextKey, setNextKey] = useState(1);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const loadedCustomers = customers.data ?? [];
  const customerOptions = [...loadedCustomers, ...addedCustomers.filter(customer =>
    !loadedCustomers.some(loaded => loaded.id === customer.id))];
  const quantities = new Map<number, number>();
  for (const line of lines) if (line.productId) quantities.set(line.productId, (quantities.get(line.productId) ?? 0) + line.quantity);
  const selected = (products.data ?? []).filter(product => quantities.has(product.id));
  const excess = selected.find(product => quantities.get(product.id)! > product.stockQuantity);
  let subtotal = 0;
  let halfGst = 0;
  for (const product of selected) {
    const base = Math.round(product.unitPrice * 100) * quantities.get(product.id)!;
    subtotal += base;
    halfGst += Math.floor((base * Math.round(product.taxRate * 100) + 10000) / 20000);
  }
  function change(key: number, update: Partial<Line>) {
    setLines(items => items.map(line => line.key === key ? {...line,...update} : line));
  }
  async function addCustomer(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (savingCustomer || busy) return;
    const input = formValues(event, quickCustomerFields);
    setCustomerError('');
    if (!input.name || !input.phone) {
      setCustomerError('Enter a name and phone number.');
      return;
    }
    setSavingCustomer(true);
    try {
      const {data: customer} = await api.post<Customer>('/api/customers', input);
      setAddedCustomers(list => [...list, customer]);
      setCustomerId(customer.id);
      setAddingCustomer(false);
    } catch (error) {
      setCustomerError(message(error));
    } finally {
      setSavingCustomer(false);
    }
  }
  async function submit(event: FormEvent) {
    event.preventDefault();
    if (excess || !customerId || addingCustomer || savingCustomer || busy) return;
    setBusy(true);
    setError('');
    try {await api.post('/api/invoices', {customerId, items:lines.map(({productId, quantity}) => ({productId, quantity}))});saved();close();}
    catch (error) {setError(message(error));}
    finally {setBusy(false);}
  }
  return <Modal title="Create invoice" close={close} busy={busy || savingCustomer}>
    <Notice text={error || customers.error || products.error}/>
    <div className="invoice-customer">
      <label><FieldLabel label="Customer"/><select form={invoiceFormId} required value={customerId || ''}
        disabled={busy || savingCustomer} onChange={e => setCustomerId(Number(e.target.value))}>
        <option value="">Select a customer</option>{customerOptions.map(c => <option key={c.id} value={c.id}>{c.name}</option>)}
      </select></label>
      <button type="button" className="secondary" aria-expanded={addingCustomer}
        aria-controls={addingCustomer ? customerFormId : undefined} disabled={busy || savingCustomer} onClick={() => {
          setAddingCustomer(open => !open);
          setCustomerError('');
        }}>{addingCustomer ? 'Cancel quick add' : <><Plus size={16}/> Quick add customer</>}</button>
    </div>
    {addingCustomer && <form id={customerFormId} className="quick-customer" onSubmit={addCustomer}>
      <Notice text={customerError}/>
      <fieldset disabled={savingCustomer}><Fields fields={quickCustomerFields}/>
        <button className="primary" disabled={savingCustomer}>{savingCustomer ? 'Saving customer…' : 'Save customer'}</button>
      </fieldset>
    </form>}
    <form id={invoiceFormId} onSubmit={submit}>
    <div className="invoice-lines">{lines.map((line, index) => <div className="invoice-line" key={line.key}>
      <label>Product {index + 1}<select required value={line.productId || ''} onChange={e => change(line.key, {productId:Number(e.target.value)})}>
        <option value="">Select a product</option>{products.data?.map(p => <option key={p.id} value={p.id}>{p.name} · {p.stockQuantity} in stock</option>)}
      </select></label>
      <label>Qty<input type="number" min={1} max={2147483647} step={1} required value={line.quantity || ''} onChange={e => change(line.key,{quantity:Number(e.target.value)})}/></label>
      <button type="button" className="icon danger" aria-label={'Remove line ' + (index + 1)}
        disabled={lines.length === 1} onClick={() => setLines(items => items.filter(item => item.key !== line.key))}><Trash2 size={17}/></button>
    </div>)}</div>
    <button type="button" className="secondary" disabled={lines.length >= 100} onClick={() => {
      setLines(items => [...items, {key:nextKey, productId:0, quantity:1}]); setNextKey(key => key + 1);
    }}><Plus size={16}/> Add line</button>
    {excess && <Notice text={'Only ' + excess.stockQuantity + ' in stock for ' + excess.name + '.'}/>}
    <dl className="totals"><div><dt>Subtotal</dt><dd>{money(subtotal / 100)}</dd></div>
      <div><dt>CGST</dt><dd>{money(halfGst / 100)}</dd></div><div><dt>SGST</dt><dd>{money(halfGst / 100)}</dd></div>
      <div><dt>Grand total</dt><dd>{money((subtotal + 2 * halfGst) / 100)}</dd></div></dl>
    <div className="dialog-actions"><button type="button" className="secondary" disabled={busy || savingCustomer} onClick={close}>Cancel</button>
      <button className="primary" disabled={busy || addingCustomer || !customerId || !!excess || !products.data?.length}>{busy ? 'Creating…' : 'Create invoice'}</button></div>
  </form></Modal>;
}
export function Invoices() {
  const {data, error, refresh} = useRecords<Invoice[]>('/api/invoices');
  const [open, setOpen] = useState(false);
  const [busy, setBusy] = useState<number>();
  const [actionError, setError] = useState('');
  async function action(invoice: Invoice, download: boolean) {
    setBusy(invoice.id); setError('');
    try {
      const path = '/api/invoices/' + invoice.id;
      if (download) {
        const response = await api.get<Blob>(path + '/pdf', {responseType:'blob'});
        const url = URL.createObjectURL(response.data);
        const anchor = document.createElement('a');
        anchor.href = url;
        anchor.download = invoice.invoiceNumber + '.pdf';
        anchor.click();
        window.setTimeout(() => URL.revokeObjectURL(url), 1000);
      } else {await api.patch(path + '/pay'); refresh();}
    } catch (error) {setError(message(error));}
    finally {setBusy(undefined);}
  }
  return <>
    <Heading title="Invoices" description="Create GST invoices and track customer payments."
      actions={<button className="primary" onClick={() => setOpen(true)}><FilePlus2 size={17}/> Create invoice</button>}/>
    <Notice text={actionError || error}/>
    <Table headings={['Invoice','Customer','Issued','Total','Status','Actions']} loading={!data && !error} rows={(data ?? []).map(invoice => [
      <strong>{invoice.invoiceNumber}</strong>, invoice.customerName, dateLabel(invoice.issuedDate), money(invoice.grandTotal),
      <span className={'badge ' + (invoice.status === 'PAID' ? 'green' : 'amber')}>{invoice.status}</span>,
      <div className="row-actions">
        {invoice.status === 'PENDING' && <button className="secondary compact" disabled={busy !== undefined} onClick={() => action(invoice,false)}>Mark paid</button>}
        <button className="icon" aria-label={'Download PDF for ' + invoice.invoiceNumber} title="Download PDF" disabled={busy !== undefined} onClick={() => action(invoice,true)}><Download size={17}/></button>
      </div>
    ])}/>
    {open && <InvoiceBuilder close={() => setOpen(false)} saved={refresh}/>}
  </>;
}

export function ScanReceipt({close, saved}: {close: () => void; saved?: () => void}) {
  const [file, setFile] = useState<File>();
  const [drag, setDrag] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  function pick(selected?: File) {
    setError('');
    if (!selected) return;
    if (selected.size > 8 * 1024 * 1024) {setError('Choose a receipt of 8 MB or less.'); setFile(undefined); return;}
    setFile(selected);
  }
  async function scan(event: FormEvent) {
    event.preventDefault();
    if (!file) return;
    setBusy(true); setError('');
    const form = new FormData(); form.append('file',file);
    try {await api.post('/api/expenses/scan',form); saved?.(); close();}
    catch (error) {setError(message(error));}
    finally {setBusy(false);}
  }
  return <Modal title="AI receipt scanner" close={close} busy={busy}><form onSubmit={scan}><Notice text={error}/>
    <label className={'dropzone' + (drag ? ' dragging' : '')}
      onDragOver={event => {event.preventDefault(); if (!busy) setDrag(true);}} onDragLeave={() => setDrag(false)}
      onDrop={event => {event.preventDefault();setDrag(false);if (!busy) pick(event.dataTransfer.files[0]);}}>
      <UploadCloud size={28}/><strong>{file ? file.name : 'Drop a receipt or choose a file'}</strong>
      <small>PDF, JPEG, or PNG · Up to 8 MB</small><input aria-label="Choose receipt file" type="file" disabled={busy}
        accept=".pdf,.jpeg,.jpg,.png" onChange={e => pick(e.target.files?.[0])}/>
    </label>
    <div className="dialog-actions"><button type="button" className="secondary" disabled={busy} onClick={close}>Cancel</button>
      <button className="primary" disabled={!file || busy}><Sparkles size={16}/>{busy ? 'Scanning receipt…' : 'Scan and save'}</button></div>
  </form></Modal>;
}
const expenseFields: Field[] = [
  {name:'vendorName',label:'Vendor',maxLength:150},{name:'category',label:'Category',maxLength:80},
  {name:'amount',label:'Total amount (INR)',type:'number',min:0.01,step:'0.01'},{name:'gstPaid',label:'GST paid (INR)',type:'number',min:0,step:'0.01',initial:0},
  {name:'expenseDate',label:'Expense date',type:'date'},
];
export function Expenses() {
  const {data, error, refresh} = useRecords<Expense[]>('/api/expenses');
  const [open, setOpen] = useState<'manual' | 'scan'>();
  return <>
    <Heading title="Expenses" description="Record business costs and scan supplier receipts." actions={<>
      <button className="secondary" onClick={() => setOpen('scan')}><Sparkles size={17}/> Scan receipt</button>
      <button className="primary" onClick={() => setOpen('manual')}><Plus size={17}/> Manual expense</button></>}/>
    <Notice text={error}/>
    <Table headings={['Vendor','Category','Date','Amount','GST paid','Source']} loading={!data && !error}
      rows={(data ?? []).map(expense => [<strong>{expense.vendorName}</strong>,expense.category,dateLabel(expense.expenseDate),
        money(expense.amount),money(expense.gstPaid),expense.aiExtracted ? <span className="badge violet">AI extracted</span> : 'Manual'])}/>
    {open === 'manual' && <Editor title="Record expense" fields={expenseFields.map(field => field.type === 'date' ? {...field,initial:today()} : field)}
      close={() => setOpen(undefined)} save={async body => {await api.post('/api/expenses',body); refresh();}}/>}
    {open === 'scan' && <ScanReceipt close={() => setOpen(undefined)} saved={refresh}/>}
  </>;
}
