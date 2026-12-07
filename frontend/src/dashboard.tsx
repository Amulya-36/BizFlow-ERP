import {useState} from 'react';
import {ArrowDownRight, ArrowRight, ArrowUpRight, CircleDollarSign, FileClock, FilePlus2, PackageOpen, Receipt, Sparkles, Wallet} from 'lucide-react';
import {Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis} from 'recharts';
import {Link, useOutletContext} from 'react-router-dom';
import {dateLabel, money, type Invoice, type Product, type Profile, type Summary} from './api';
import {InvoiceBuilder, ScanReceipt} from './billing';
import {Heading, Notice, useRecords} from './ui';

const metrics = [
  {key:'totalRevenue', label:'Total revenue', Icon:CircleDollarSign, color:'blue', hint:'Paid invoices'},
  {key:'pendingReceivables', label:'Pending bills', Icon:FileClock, color:'amber', hint:'Awaiting payment'},
  {key:'totalExpenses', label:'Total expenses', Icon:Receipt, color:'violet', hint:'Recorded business expenses'},
  {key:'netProfit', label:'Net profit', Icon:Wallet, color:'green', hint:'Revenue less expenses'},
] as const;
const monthLabel = (date: string) => new Intl.DateTimeFormat('en-IN', {month:'short', timeZone:'UTC'}).format(new Date(date + '-01'));

export function Dashboard() {
  const {role} = useOutletContext<Profile>();
  return role === 'ADMIN' ? <AdminDashboard/> : <StaffDashboard/>;
}

function StaffDashboard() {
  const invoices = useRecords<Invoice[]>('/api/invoices');
  const inventory = useRecords<Product[]>('/api/products/low-stock');
  const [action, setAction] = useState<'invoice' | 'scan'>();
  const pending = invoices.data?.filter(invoice => invoice.status === 'PENDING');
  const amount = pending?.reduce((total, invoice) => total + Math.round(invoice.grandTotal * 100), 0);

  return <>
    <Heading title="Dashboard" description="Track pending invoices and products that need restocking."
      actions={<>
        <button className="secondary" onClick={() => setAction('scan')}><Sparkles size={17}/> Scan receipt</button>
        <button className="primary" onClick={() => setAction('invoice')}><FilePlus2 size={17}/> Create invoice</button>
      </>}/>
    <Notice text={invoices.error || inventory.error}/>
    <div className="dashboard-grid">
      <section className="panel stock-panel">
        <div className="panel-heading"><div><h2>Pending invoices</h2><p>{pending ? pending.length + ' awaiting payment' : 'Awaiting payment'}</p></div>
          <span className="metric-icon amber"><FileClock size={19}/></span></div>
        <p className="pending-amount"><strong>{amount === undefined ? '—' : money(amount / 100)}</strong></p>
        <Link to="/invoices" className="panel-link">View invoices <ArrowRight size={15}/></Link>
      </section>
      <LowStockAlerts products={inventory.data} count={inventory.data?.length}/>
    </div>
    {action === 'invoice' && <InvoiceBuilder close={() => setAction(undefined)} saved={() => {
      invoices.refresh();
      inventory.refresh();
    }}/>}
    {action === 'scan' && <ScanReceipt close={() => setAction(undefined)}/>}
  </>;
}

function LowStockAlerts({products, count}: {products?: Product[]; count?: number}) {
  return <section className="panel stock-panel"><div className="panel-heading"><div><h2>Low stock alerts</h2>
    <p>{count === undefined ? 'Inventory thresholds' : count + ' products at or below threshold'}</p></div>
    <span className="metric-icon amber"><PackageOpen size={19}/></span></div>
    <ul className="stock-list">{products?.slice(0, 5).map(product => <li key={product.id}>
      <div><strong>{product.name}</strong><small>{product.sku}</small></div><span className="badge red">{product.stockQuantity} left</span>
    </li>)}</ul>
    {products?.length === 0 && <p className="muted">All products are above their stock threshold.</p>}
    <Link to="/inventory" className="panel-link">View inventory <ArrowRight size={15}/></Link>
  </section>;
}

function AdminDashboard() {
  const summary = useRecords<Summary>('/api/dashboard/summary');
  const inventory = useRecords<Product[]>('/api/products/low-stock');
  return <>
    <Heading title="Dashboard" description="Track your sales, expenses, and stock at a glance."
      actions={<Link className="primary" to="/invoices">View invoices <ArrowRight size={17}/></Link>}/>
    <Notice text={summary.error || inventory.error}/>
    <section className="metrics" aria-label="Business totals">{metrics.map(({key, label, Icon, color, hint}) => (
      <article key={key} className="panel metric"><div className="metric-top"><span className={'metric-icon ' + color}><Icon size={19}/></span><span>{label}</span></div>
        <strong>{summary.data ? money(summary.data[key]) : '—'}</strong><small>{hint}</small></article>
    ))}</section>
    <div className="dashboard-grid">
      <section className="panel chart-panel"><div className="panel-heading"><div><h2>Income vs. expenses</h2><p>Last six months</p></div>
        <div className="legend"><span><i/> Income</span><span><i/> Expenses</span></div></div>
        <div className="chart" aria-label="Monthly income and expenses">
          {summary.data && <ResponsiveContainer width="100%" height="100%"><BarChart data={summary.data.monthlySeries} barGap={5} margin={{left: 1, right: 8, top: 14}}>
            <CartesianGrid vertical={false} stroke="#e6eaf2" strokeDasharray="3 4"/>
            <XAxis dataKey="month" tickFormatter={monthLabel} axisLine={false} tickLine={false} tick={{fill:'#64748b',fontSize:12}}/>
            <YAxis width={48} axisLine={false} tickLine={false} tick={{fill:'#64748b',fontSize:11}}
              tickFormatter={v => v >= 1000 ? '₹' + (v / 1000) + 'k' : '₹' + v}/>
            <Tooltip formatter={v => money(Number(v))} labelFormatter={v => monthLabel(String(v))} cursor={{fill:'#f1f5ff'}}/>
            <Bar name="Income" dataKey="income" fill="#405ee8" radius={[5,5,0,0]} maxBarSize={27}/>
            <Bar name="Expenses" dataKey="expenses" fill="#a8b9ff" radius={[5,5,0,0]} maxBarSize={27}/>
          </BarChart></ResponsiveContainer>}
        </div>
      </section>
      <LowStockAlerts products={inventory.data} count={summary.data?.lowStockCount}/>
    </div>
    <section className="panel activity-panel"><div className="panel-heading"><div><h2>Recent activity</h2><p>Latest changes in your workspace</p></div></div>
      <ul className="activity">{summary.data?.recentActivity.map(event => <li key={event.id}>
        <span className="event-icon">{event.action.startsWith('Recorded') ? <ArrowDownRight size={16}/> : <ArrowUpRight size={16}/>}</span>
        <div><strong>{event.action}</strong><small>{event.userName}</small></div><time dateTime={event.createdAt}>{dateLabel(event.createdAt)}</time>
      </li>)}</ul>
      {summary.data?.recentActivity.length === 0 && <p className="muted">No activity yet.</p>}
    </section>
  </>;
}
