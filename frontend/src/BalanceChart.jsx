import {
  Bar, BarChart, ResponsiveContainer, Tooltip, XAxis,
} from 'recharts';
import { money } from './api';

export default function BalanceChart({ accounts }) {
  return <ResponsiveContainer width="100%" height="100%"><BarChart data={accounts} margin={{ top: 7, right: 8, left: 8, bottom: 0 }}>
    <XAxis dataKey="name" axisLine={false} tickLine={false} tick={{ fill: '#87918b', fontSize: 10 }} dy={5} />
    <Tooltip formatter={(value) => money(value)} contentStyle={{ border: '1px solid #e3e9e3', borderRadius: 8, fontSize: 12 }} />
    <Bar dataKey="balance" fill="#80b394" radius={[3, 3, 0, 0]} maxBarSize={36} />
  </BarChart></ResponsiveContainer>;
}