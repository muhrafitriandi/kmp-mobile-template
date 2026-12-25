import sys,glob,struct,collections,os
P='com.yandey.kmplate.dev'
def tables():
    from perfetto.trace_processor import TraceProcessor
    for f in sorted(glob.glob('trace-*.pftrace')):
        print('\n#####',f,os.path.getsize(f))
        try: tp=TraceProcessor(trace=f)
        except Exception as e: print(e); continue
        def q(t,s):
            print('--',t)
            try:
                for r in tp.query(s): print('  ',' | '.join(str(v) for v in r.__dict__.values()))
            except Exception as e: print('  error',str(e)[:300])
        app=f"(select upid from process where name='{P}' or cmdline like '{P}%')"
        q('main thread state, ms',f"select state, round(sum(dur)/1e6) ms, count(*) n, round(max(dur)/1e6,1) mx from thread_state join thread using(utid) where upid in {app} and is_main_thread=1 and dur>0 group by state order by 2 desc")
        q('RenderThread state, ms',f"select state, round(sum(dur)/1e6) ms, round(max(dur)/1e6,1) mx from thread_state join thread using(utid) where upid in {app} and thread.name='RenderThread' and dur>0 group by state order by 2 desc")
        q('app threads by CPU, ms',f"select replace(replace(thread.name,rtrim(thread.name,'0123456789'),''),'','') as x, substr(thread.name,1,14) nm, count(distinct utid) t, round(sum(dur)/1e6) ms from sched join thread using(utid) where upid in {app} group by nm order by ms desc limit 14")
        q('processes by CPU, ms',"select process.name, round(sum(dur)/1e6) ms from sched join thread using(utid) left join process using(upid) where utid!=0 group by 1 order by 2 desc limit 8")
        q('main thread slices, total',f"select substr(slice.name,1,70) nm, count(*) n, round(sum(slice.dur)/1e6) ms, round(max(slice.dur)/1e6,1) mx from slice join thread_track on slice.track_id=thread_track.id join thread using(utid) where upid in {app} and is_main_thread=1 group by nm order by ms desc limit 28")
        q('GC and others',f"select substr(slice.name,1,60) nm, thread.name, count(*) n, round(sum(slice.dur)/1e6) ms, round(max(slice.dur)/1e6,1) mx from slice join thread_track on slice.track_id=thread_track.id join thread using(utid) where upid in {app} and is_main_thread=0 group by nm order by ms desc limit 14")
        tp.close()
def samples(f='samples.trace'):
    if not os.path.exists(f): return
    d=open(f,'rb').read(); e=d.index(b'*end\n')+5; h=d[:e].decode('utf8','replace').split('\n'); names={};sec='';main=None
    for l in h:
        if l.startswith('*'): sec=l; continue
        c=l.split('\t')
        if sec=='*methods' and len(c)>2: names[int(c[0],16)]=c[1]+'.'+c[2]
        if sec=='*threads' and len(c)>1 and c[1]=='main': main=int(c[0])
    b=d[e:]; m,v,off=struct.unpack('<IHH',b[:8]); rec=struct.unpack('<H',b[16:18])[0] if v>=3 else 10
    print('\n##### samples main',main,'version',v,'record',rec)
    inc=collections.Counter();slf=collections.Counter();st=[];last=None
    for o in range(off,len(b)-rec+1,rec):
        t,a=struct.unpack('<HI',b[o:o+6]); w=struct.unpack('<I',b[o+rec-4:o+rec])[0]; cpu=struct.unpack('<I',b[o+6:o+10])[0]
        if t!=main: continue
        if last is not None:
            dt=cpu-last
            for x in set(st): inc[x]+=dt
            if st: slf[st[-1]]+=dt
        last=cpu; k=a&3; mid=a&~3
        if k==0: st.append(mid)
        elif st: st.pop()
    tot=sum(slf.values()) or 1
    print('main CPU ms',tot//1000)
    n=lambda i:names.get(i,hex(i))
    print('-- inclusive'); [print(f'  {c/tot:5.1%} {c//1000:6} ms {n(i)}') for i,c in inc.most_common(170)]
    print('-- self'); [print(f'  {c/tot:5.1%} {n(i)}') for i,c in slf.most_common(40)]
tables(); samples()
