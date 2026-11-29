import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'

export function CategoryBarChart({ data }: { data: { category: string; total: number }[] }) {
  return <ResponsiveContainer width="100%" height="100%">
    <BarChart data={data} margin={{ top: 8, right: 12, bottom: 4, left: -18 }}>
      <CartesianGrid stroke="#E8D2BC" vertical={false} />
      <XAxis dataKey="category" tick={{ fill: '#765743', fontSize: 11 }} axisLine={false} tickLine={false} />
      <YAxis allowDecimals={false} tick={{ fill: '#765743', fontSize: 11 }} axisLine={false} tickLine={false} />
      <Tooltip cursor={{ fill: '#F8DCE0' }} contentStyle={{ border: '1px solid #4A3321', borderRadius: 8, background: '#FFFBF5' }} />
      <Bar dataKey="total" fill="#EFB3BF" radius={[4, 4, 0, 0]} maxBarSize={54} />
    </BarChart>
  </ResponsiveContainer>
}
