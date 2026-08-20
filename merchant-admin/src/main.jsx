import React, { useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import { getDashboard } from './api';
import './styles.css';

function App() {
  const [dashboard, setDashboard] = useState({ totalOrders: 0, completedOrders: 0, completedRevenueFen: 0 });
  useEffect(() => { getDashboard().then(setDashboard).catch(() => {}); }, []);
  return <div className="shell">
    <aside><div className="brand"><span>W</span><div><b>wmApplet</b><small>商家工作台</small></div></div><nav><a className="active">今日概览</a><a>订单处理</a><a>商品与库存</a><a>配送规则</a><a>经营报表</a></nav><div className="profile"><div className="avatar">好</div><div><b>示例好味道</b><small>店铺管理员</small></div></div></aside>
    <main><header><div><p className="eyebrow">STORE / 运营脉搏</p><h1>把每一单，做得刚刚好。</h1><p className="muted">今天是门店营业的第 18 天，配送和自提都在你的掌控中。</p></div><button className="ghost">店铺营业中 <i></i></button></header>
      <section className="metrics"><Metric label="今日营业额" value={`¥${(dashboard.completedRevenueFen / 100).toFixed(2)}`} note="已完成订单"/><Metric label="完成订单" value={dashboard.completedOrders} note="实时更新"/><Metric label="待处理订单" value={dashboard.totalOrders - dashboard.completedOrders} note="需要关注"/></section>
      <section className="grid"><div className="panel wide"><div className="panel-head"><div><p className="eyebrow">ORDERS</p><h2>订单处理</h2></div><button className="text-btn">查看全部 →</button></div><div className="empty"><div className="empty-mark">✓</div><b>今天还没有待处理订单</b><span>新订单会在这里出现，保持营业即可。</span></div></div><div className="panel"><div className="panel-head"><div><p className="eyebrow">STORE HEALTH</p><h2>店铺状态</h2></div></div><div className="health"><div><span>营业时间</span><b>10:00 — 22:00</b></div><div><span>配送半径</span><b>5.0 km</b></div><div><span>当前抽佣</span><b>5.00%</b></div></div></div></section>
    </main></div>
}
function Metric({ label, value, note }) { return <div className="metric"><span>{label}</span><strong>{value}</strong><small>{note}</small></div> }
createRoot(document.getElementById('root')).render(<App />);
