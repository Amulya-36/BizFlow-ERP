import {ArrowDownRight, ArrowRight, ArrowUpRight, CircleDollarSign, FileClock, PackageOpen, Receipt, Wallet} from 'lucide-react';
import {Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis} from 'recharts';
import {Link} from 'react-router-dom';
import {dateLabel, money, type Product, type Summary} from './api';
import {Heading, Notice, useRecords} from './ui';

const metrics = [
  {key:'totalRevenue', label:'Total revenue', Icon:CircleDollarSign, color:'blue', hint:'Paid invoices'},
  {key:'pendingReceivables', label:'Pending bills', Icon:FileClock, color:'amber', hint:'Awaiting payment'},
  {key:'totalExpenses', label:'Total expenses', Icon:Receipt, color:'violet', hint:'Recorded business expenses'},
  {key:'netProfit', label:'Net profit', Icon:Wallet, color:'green', hint:'Revenue less expenses'},
] as const;
const monthLabel = (date: string) => new Intl.DateTimeFormat('en-IN', {month:'short', timeZone:'UTC'}).format(new Date(date + '-01'));

export function Dashboard() {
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
      <section className="panel stock-panel"><div className="panel-heading"><div><h2>Low stock alerts</h2><p>{summary.data ? summary.data.lowStockCount + ' products at or below threshold' : 'Inventory thresholds'}</p></div>
        <span className="metric-icon amber"><PackageOpen size={19}/></span></div>
        <ul className="stock-list">{inventory.data?.slice(0, 5).map(product => <li key={product.id}>
          <div><strong>{product.name}</strong><small>{product.sku}</small></div><span className="badge red">{product.stockQuantity} left</span>
        </li>)}</ul>
        {inventory.data?.length === 0 && <p className="muted">All products are above their stock threshold.</p>}
        <Link to="/inventory" className="panel-link">View inventory <ArrowRight size={15}/></Link>
      </section>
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
