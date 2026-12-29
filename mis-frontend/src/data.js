export const today = () => new Date(Date.now() - new Date().getTimezoneOffset()*60000).toISOString().slice(0,10);
export const money = value => Number(value || 0).toLocaleString('en-IN', {style:'currency',currency:'INR',maximumFractionDigits:2});
export const uid = prefix => `${prefix}-${Date.now().toString(36).toUpperCase()}-${Math.random().toString(36).slice(2,6).toUpperCase()}`;
export const subtotal = e => Math.round(Number(e.quantity)*Number(e.rate)*100)/100;
export const tax = e => Math.round(subtotal(e)*Number(e.gst)/100*100)/100;
export const total = e => Math.round((subtotal(e)+tax(e))*100)/100;
export const paid = (e, payments) => Math.round(payments.filter(p=>p.estimateId===e.id).reduce((sum,p)=>sum+Number(p.amount),0)*100)/100;
export const balance = (e, payments) => Math.max(0,Math.round((total(e)-paid(e,payments))*100)/100);
export const paymentStatus = (e,payments) => balance(e,payments)===0?'Paid':paid(e,payments)>0?'Partial':'Pending';
