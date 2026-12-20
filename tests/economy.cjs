// Run with node tests/economy.cjs. No browser, dependencies or saved game required.
const assert = require('node:assert/strict'),
  fs = require('node:fs'),
  vm = require('node:vm');
const ctx = vm.createContext({
  console,
  assert,
  notify() {},
  go() {},
  esc: String,
  btn: String,
  money: String,
});
for (const f of ['sim', 'market', 'design', 'lab'])
  vm.runInContext(fs.readFileSync(__dirname + '/../' + f + '.js', 'utf8'), ctx);
vm.runInContext(
  String.raw`
const s=createGame('Test',0);
const days=n=>{for(let i=0;i<n;i++)advance(s)};
Design.action(s,'d-start');assert.equal(s.development.end,25);
days(25);const p=s.products[0];assert.equal(p.stats.perf,16);
order(s,p,0,10000);
const first=s.queue[0];assert.equal(first.setup,2200);
assert.equal(quote(s,p,0,5000).setup,0);assert.equal(quote(s,p,0,5000).start,first.end);
days(first.end-s.day);
assert.equal(p.stock+p.sold+p.scrap,10000);
assert.ok(p.sold>0);
days(79);
console.log('First lot',s.day,p.sold,p.stock,s.cash);
assert.ok(s.cash>85000);
assert.ok(s.market.seen[p.id].clone&&s.market.seen[p.id].board);
assert.ok(s.market.rivals.every(r=>r.gen>0));
assert.ok(s.market.posts.some(x=>x.product===p.id));
Lab.action(s,'l-test','software');assert.equal(p.lab.logs[0].good,false);
Lab.action(s,'l-start','sdk');days(4);
Lab.action(s,'l-test','software');assert.equal(p.lab.logs[0].good,true);
Lab.action(s,'l-start','board');days(7);
assert.ok(issues(p).some(t=>t.includes('помехи')));
Lab.action(s,'l-route','2');Lab.action(s,'l-start','board');days(9);
assert.equal(p.board.rev,2);assert.ok(!issues(p).some(t=>t.includes('помехи')));
Lab.input(s,{id:'lab-code',value:'void main(void) {\n  wifi_send(42);\n}'});Lab.action(s,'l-start','sdk');assert.ok(!p.lab.job);
Design.action(s,'d-research','arch2');assert.ok(!s.research);
Design.action(s,'d-research','arch1');days(14);assert.equal(Design.effect(s,'arch'),1);
Design.revise(s,p);Object.assign(s.designDraft.spec,{bits:16,arch:'16-бит',mhz:24,dma:1});
Design.action(s,'d-start');days(35);
const second=s.products[1];assert.equal(second.parent,p.id);assert.ok(second.stats.perf>p.stats.perf);
order(s,second,1,10000);assert.ok(s.queue[0].shortage);days(s.queue[0].end-s.day+1);assert.ok(second.sold>0);
manage(s,'contract','3000');days(30);assert.equal(s.contract,null);
assert.ok(quote({...s,day:97},second,0,10000).shortage);
manage(s,'hire','0');manage(s,'hire','1');manage(s,'hire','2');assert.equal(s.staff.length,2);
manage(s,'office');manage(s,'hire','2');assert.equal(s.staff.length,3);
manage(s,'borrow');manage(s,'repay');assert.equal(s.debt,0);
const flat=createGame('Flat',1);flat.cash=0;
for(let i=0;i<30;i++)advance(flat);assert.ok(flat.over);
for(let i=0;i<720;i++){
 if(!s.queue.length&&second.stock<5000&&s.cash>44000)order(s,second,0,25000);
 days(1);assert.ok(Number.isFinite(s.cash)&&second.stock>=0);
}
console.log('Long run',s.day,s.cash,s.units,s.rep,s.market.rivals.map(r=>r.gen));assert.ok(!s.over);
assert.equal(Design.tech.length,50);
`,
  ctx,
);
