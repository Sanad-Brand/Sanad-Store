(() => {
  const css = `
  #zahya-help-launch{position:fixed;bottom:22px;left:20px;z-index:9998;border:0;border-radius:999px;padding:14px 19px;background:#1f1715;color:#f7e8d1;box-shadow:0 12px 35px #0004;font-weight:800}
  #zahya-help-launch span{color:#d4ae70}
  #zahya-help-panel{position:fixed;z-index:9999;inset:auto 14px 82px 14px;max-width:430px;height:min(690px,78vh);margin-left:auto;background:#fffaf5;color:#241c19;border:1px solid #dfc9aa;border-radius:24px;box-shadow:0 25px 80px #0005;display:none;overflow:hidden;font-family:inherit}
  #zahya-help-panel.open{display:flex;flex-direction:column}
  #zahya-help-panel .zh-head{background:#241c19;color:#fff2df;padding:17px;display:flex;justify-content:space-between;align-items:center}
  #zahya-help-panel .zh-body{padding:14px;overflow:auto;flex:1;background:#f7f1eb}
  #zahya-help-panel .zh-bubble{max-width:88%;padding:10px 13px;margin:8px 0;border-radius:16px;background:white;box-shadow:0 2px 8px #0000000b;white-space:pre-wrap;overflow-wrap:anywhere;font-size:13px}
  #zahya-help-panel .zh-bubble.mine{margin-right:auto;background:#e3f4dc;border-bottom-right-radius:5px}
  #zahya-help-panel .zh-bubble.theirs{margin-left:auto;border-bottom-left-radius:5px}
  #zahya-help-panel .zh-meta{font-size:10px;color:#88796e;margin-top:5px;text-align:left}
  #zahya-help-panel .zh-compose{display:flex;gap:7px;padding:10px;background:#fff;border-top:1px solid #eadfd4}
  #zahya-help-panel input,#zahya-help-panel select{min-width:0;flex:1;border:1px solid #e0d4c8;border-radius:13px;padding:11px;background:white;color:#241c19}
  #zahya-help-panel button.zh-send{border:0;border-radius:13px;background:#241c19;color:white;padding:0 16px;font-weight:700}
  #zahya-help-panel .zh-category{display:grid;grid-template-columns:1fr 1fr;gap:8px}
  #zahya-help-panel .zh-category button{border:1px solid #d9c5aa;background:white;border-radius:14px;padding:13px 8px;color:#30231c;font-size:12px}
  #zahya-profile-card{position:fixed;z-index:9997;right:14px;bottom:18px;background:#fffaf5;color:#241c19;border:1px solid #dfc9aa;border-radius:20px;padding:12px;box-shadow:0 12px 40px #0003;display:none;max-width:280px}
  #zahya-profile-card.open{display:block}
  #zahya-profile-card img{width:52px;height:52px;border-radius:50%;object-fit:cover;background:#eadccc}
  #zahya-profile-card button,#zahya-support-admin button{border:0;border-radius:10px;padding:9px 12px;background:#241c19;color:#fff;font-size:12px}
  #zahya-support-admin{position:fixed;z-index:9996;inset:5vh 3vw;background:#fffaf5;color:#241c19;border-radius:22px;box-shadow:0 20px 80px #0007;display:none;overflow:auto;padding:18px}
  #zahya-support-admin.open{display:block}
  #zahya-support-admin table{width:100%;border-collapse:collapse;font-size:12px}
  #zahya-support-admin td,#zahya-support-admin th{padding:9px;border-bottom:1px solid #eadfd4;text-align:right}
  .zh-dark #zahya-help-panel,.zahya-dark #zahya-help-panel,.zh-dark #zahya-profile-card,.zahya-dark #zahya-profile-card,.zahya-dark #zahya-support-admin{background:#211a18;color:#f7eadb;border-color:#574333}
  .zahya-dark #zahya-help-panel .zh-body{background:#181311}
  .zahya-dark #zahya-help-panel .zh-bubble{background:#302622;color:#f7eadb}
  .zahya-dark #zahya-help-panel .zh-bubble.mine{background:#304634}
  .zahya-dark #zahya-help-panel input,.zahya-dark #zahya-help-panel select{background:#302622;color:#fff;border-color:#5b493d}
  @media(max-width:560px){#zahya-help-panel{inset:auto 7px 76px 7px;height:76vh}#zahya-help-launch{bottom:14px;left:12px}}
  `;
  const style=document.createElement('style');style.textContent=css;document.head.appendChild(style);
  let current=null, poll=null, busy=false, agentMode=false;
  const $=id=>document.getElementById(id);
  const esc=s=>String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
  async function ready(){return new Promise(resolve=>{let n=0;const t=setInterval(()=>{n++;if(typeof supabaseClient!=='undefined'&&typeof state!=='undefined'){clearInterval(t);resolve(true)}if(n>80){clearInterval(t);resolve(false)}},250)})}
  function sessionUser(){return supabaseClient.auth.getUser().then(r=>r.data.user||null)}
  function renderShell(){
    if($('zahya-help-launch'))return;
    const b=document.createElement('button');b.id='zahya-help-launch';b.innerHTML='✦ <span>مساعدة زاهية</span>';b.onclick=toggleChat;document.body.appendChild(b);
    const p=document.createElement('section');p.id='zahya-help-panel';p.innerHTML='<div class="zh-head"><div><b>خدمة عملاء زاهية</b><div style="font-size:10px;opacity:.75">مساعدتك أولويتنا</div></div><button id="zh-close" style="background:none;color:white;border:0;font-size:22px">×</button></div><div class="zh-body" id="zh-chat-body"></div><div class="zh-compose" id="zh-compose" style="display:none"><input id="zh-message" placeholder="اكتب رسالتك..." maxlength="8000"><button class="zh-send" id="zh-send">إرسال</button></div>';
    document.body.appendChild(p);$('zh-close').onclick=()=>p.classList.remove('open');$('zh-send').onclick=sendMessage;$('zh-message').addEventListener('keydown',e=>{if(e.key==='Enter')sendMessage()});
  }
  async function toggleChat(){
    const p=$('zahya-help-panel');p.classList.toggle('open');if(!p.classList.contains('open'))return;
    const user=await sessionUser();if(!user){$('zh-chat-body').innerHTML='<p>سجّل دخولك في حساب زاهية علشان نقدر نتابع طلبك ومحادثتك بأمان.</p><button onclick="document.querySelector(\'[onclick*=openCustomerAccountModal]\')?.click()">تسجيل الدخول</button>';return}
    if(current){await loadMessages();return}
    $('zh-chat-body').innerHTML='<h3 style="font-weight:800;margin:4px 0 12px">إيه نوع المساعدة اللي محتاجها؟</h3><div class="zh-category">'+[['orders','متابعة أوردر'],['products','استفسار عن منتج'],['delivery','الشحن والتوصيل'],['returns','استبدال أو استرجاع'],['payment','الدفع والخصومات'],['complaint','شكوى أو مشكلة أخرى']].map(([v,t])=>'<button data-cat="'+v+'">'+t+'</button>').join('')+'</div>';
    $('zh-chat-body').querySelectorAll('[data-cat]').forEach(x=>x.onclick=()=>createConversation(x.dataset.cat,x.textContent));
  }
  async function createConversation(category,label){
    const user=await sessionUser();if(!user)return;
    const {data,error}=await supabaseClient.from('support_conversations').insert({customer_id:user.id,category,subject:label,status:'bot'}).select().single();
    if(error){alert('تعذر بدء المحادثة: '+error.message);return}current=data;
    const {error:msgErr}=await supabaseClient.from('support_messages').insert({conversation_id:current.id,sender_id:user.id,sender_type:'customer',body:'أحتاج مساعدة بخصوص: '+label});
    if(msgErr)console.error(msgErr);
    $('zh-compose').style.display='flex';await loadMessages();await askAI('أحتاج مساعدة بخصوص: '+label);
    if(poll)clearInterval(poll);poll=setInterval(loadMessages,2500);
  }
  async function loadMessages(){
    if(!current)return;
    const {data,error}=await supabaseClient.from('support_messages').select('*').eq('conversation_id',current.id).order('created_at');
    if(error)return;
    const body=$('zh-chat-body');const scroll=body.scrollTop+body.clientHeight>=body.scrollHeight-80;
    body.innerHTML=(data||[]).map(m=>{const mine=m.sender_type==='customer';const checks=mine?(m.read_at?'✓✓':m.delivered_at?'✓✓':'✓'):'';return '<div class="zh-bubble '+(mine?'mine':'theirs')+'"><b style="font-size:10px">'+esc(m.sender_name||(mine?'أنت':m.sender_type==='agent'?'خدمة العملاء':'مساعد زاهية'))+'</b><div>'+esc(m.body)+'</div><div class="zh-meta">'+new Date(m.created_at).toLocaleTimeString('ar-EG',{hour:'2-digit',minute:'2-digit'})+' <span style="color:'+(m.read_at?'#16a34a':'#7c8b8c')+'">'+checks+'</span></div></div>'}).join('');
    if(scroll)body.scrollTop=body.scrollHeight;
    await supabaseClient.from('support_messages').update({delivered_at:new Date().toISOString()}).eq('conversation_id',current.id).eq('sender_type','customer').is('delivered_at',null);
    const {data:conv}=await supabaseClient.from('support_conversations').select('status,assigned_agent_name').eq('id',current.id).single();
    if(conv?.status==='assigned'&&conv.assigned_agent_name&&!body.dataset.welcomed){body.dataset.welcomed='1';await supabaseClient.from('support_messages').insert({conversation_id:current.id,sender_type:'system',sender_name:'زاهية',body:'أهلًا بيك! معاك '+conv.assigned_agent_name+' من خدمة عملاء زاهية، وهتابع معاك لحد ما نحل المشكلة.'});}
    if(conv?.status==='closed'){$('zh-compose').style.display='none';showSurvey();}
  }
  async function askAI(message){
    const {data,error}=await supabaseClient.functions.invoke('zahya-support-ai',{body:{conversation_id:current.id,message}});
    if(error)console.error('AI support error',error);
    await loadMessages();
  }
  async function sendMessage(){
    if(busy||!current)return;const input=$('zh-message');const body=input.value.trim();if(!body)return;busy=true;input.value='';
    const user=await sessionUser();const {error}=await supabaseClient.from('support_messages').insert({conversation_id:current.id,sender_id:user.id,sender_type:'customer',body});
    busy=false;if(error){alert('تعذر إرسال الرسالة');return}await loadMessages();
    const {data:conv}=await supabaseClient.from('support_conversations').select('status').eq('id',current.id).single();
    if(conv?.status==='bot')await askAI(body);
  }
  async function showSurvey(){
    if($('zh-survey'))return;const box=document.createElement('div');box.id='zh-survey';box.style.cssText='padding:12px;background:#fff;border-radius:14px;margin:10px 0;color:#241c19';
    box.innerHTML='<b>قيّم تجربتك مع زاهية</b><p style="font-size:12px">تقييم البراند</p><select id="zh-brand-rate"><option value="5">5 - ممتاز</option><option value="4">4 - جيد جدًا</option><option value="3">3 - جيد</option><option value="2">2 - مقبول</option><option value="1">1 - ضعيف</option></select><p style="font-size:12px">تقييم موظف خدمة العملاء (إن وُجد)</p><select id="zh-agent-rate"><option value="">لا يوجد موظف</option><option value="5">5</option><option value="4">4</option><option value="3">3</option><option value="2">2</option><option value="1">1</option></select><textarea id="zh-survey-note" placeholder="ملاحظاتك (اختياري)" style="width:100%;padding:9px;border:1px solid #ddd;margin-top:8px"></textarea><button id="zh-survey-submit" style="margin-top:8px">إرسال التقييم</button>';
    $('zh-chat-body').appendChild(box);$('zh-survey-submit').onclick=async()=>{const user=await sessionUser();const {data:conv}=await supabaseClient.from('support_conversations').select('assigned_agent_id,assigned_agent_name').eq('id',current.id).single();const agent=$('zh-agent-rate').value;const {error}=await supabaseClient.from('support_surveys').insert({conversation_id:current.id,customer_id:user.id,agent_id:conv?.assigned_agent_id||null,agent_name:conv?.assigned_agent_name||null,brand_rating:Number($('zh-brand-rate').value),agent_rating:agent?Number(agent):null,comment:$('zh-survey-note').value});if(error)alert('تعذر حفظ التقييم');else{$('zh-survey-submit').disabled=true;$('zh-survey-submit').textContent='شكرًا لتقييمك ❤️'}};
  }
  function addProfileShortcut(){
    if($('zahya-profile-card'))return;const el=document.createElement('div');el.id='zahya-profile-card';el.innerHTML='<div style="display:flex;gap:10px;align-items:center"><img id="zh-avatar" alt="صورة الحساب"><div><b id="zh-profile-name">حسابي</b><div style="font-size:10px">ملفك الشخصي</div></div></div><label style="display:block;margin-top:10px;font-size:12px">تغيير صورة الحساب<input id="zh-avatar-file" type="file" accept="image/png,image/jpeg,image/webp" style="display:block;width:100%;font-size:11px;margin-top:6px"></label><button id="zh-profile-save" style="margin-top:9px">حفظ الصورة</button>';document.body.appendChild(el);
    const btn=document.createElement('button');btn.id='zh-profile-toggle';btn.textContent='👤';btn.style.cssText='position:fixed;right:16px;bottom:20px;z-index:9997;border:0;border-radius:50%;width:48px;height:48px;background:#d4ae70;color:#241c19;font-size:20px';btn.onclick=()=>el.classList.toggle('open');document.body.appendChild(btn);
    $('zh-profile-save').onclick=saveAvatar;
  }
  async function saveAvatar(){
    const user=await sessionUser();const file=$('zh-avatar-file').files[0];if(!user||!file)return alert('اختار صورة الأول');if(file.size>5*1024*1024)return alert('حجم الصورة لازم يكون أقل من 5 ميجابايت');
    const ext=file.type==='image/png'?'png':file.type==='image/webp'?'webp':'jpg';const path=user.id+'/avatar.'+ext;
    const {error:upErr}=await supabaseClient.storage.from('customer-avatars').upload(path,file,{upsert:true,contentType:file.type});if(upErr)return alert('تعذر رفع الصورة: '+upErr.message);
    const {data:signed}=await supabaseClient.storage.from('customer-avatars').createSignedUrl(path,3600);
    const {error}=await supabaseClient.from('customer_profiles').update({avatar_path:path}).eq('user_id',user.id);if(error)return alert('تعذر حفظ الصورة');
    $('zh-avatar').src=signed.signedUrl;alert('تم تحديث صورة الحساب');
  }
  async function showSupportAdmin(){
    let panel=$('zahya-support-admin');if(!panel){panel=document.createElement('section');panel.id='zahya-support-admin';document.body.appendChild(panel)}
    panel.classList.add('open');panel.innerHTML='<div style="display:flex;justify-content:space-between;align-items:center"><h2 style="font-size:22px;font-weight:800">مركز خدمة العملاء</h2><button id="zh-admin-close">إغلاق</button></div><div style="display:flex;gap:8px;flex-wrap:wrap;margin:12px 0"><button id="zh-export-customers">تصدير العملاء CSV</button><button id="zh-export-surveys">تصدير التقييمات CSV</button></div><div id="zh-admin-list">جاري تحميل المحادثات...</div>';
    $('zh-admin-close').onclick=()=>panel.classList.remove('open');$('zh-export-customers').onclick=()=>exportRows('customer_profiles','zahya-customers.csv');$('zh-export-surveys').onclick=()=>exportRows('support_surveys','zahya-support-surveys.csv');await loadAdminConversations();
  }
  async function loadAdminConversations(){
    const {data,error}=await supabaseClient.from('support_conversations').select('id,category,status,subject,created_at,assigned_agent_name').order('updated_at',{ascending:false}).limit(100);
    if(error){$('zh-admin-list').textContent='ليس لديك صلاحية الوصول لمحادثات العملاء.';return}
    $('zh-admin-list').innerHTML='<table><thead><tr><th>التصنيف</th><th>الحالة</th><th>الموظف</th><th>التاريخ</th><th></th></tr></thead><tbody>'+(data||[]).map(c=>'<tr><td>'+esc(c.subject||c.category)+'</td><td>'+esc(c.status)+'</td><td>'+esc(c.assigned_agent_name||'—')+'</td><td>'+new Date(c.created_at).toLocaleString('ar-EG')+'</td><td><button data-open-conv="'+c.id+'">فتح</button></td></tr>').join('')+'</tbody></table>';
    $('zh-admin-list').querySelectorAll('[data-open-conv]').forEach(b=>b.onclick=()=>openAgentConversation(b.dataset.openConv));
  }
  async function openAgentConversation(id){
    const {data:conv}=await supabaseClient.from('support_conversations').select('*').eq('id',id).single();if(!conv)return;
    const {data:msgs}=await supabaseClient.from('support_messages').select('*').eq('conversation_id',id).order('created_at');
    $('zh-admin-list').innerHTML='<h3 style="font-weight:800">محادثة '+esc(conv.category)+'</h3><div style="max-height:45vh;overflow:auto;background:#f4eee7;padding:12px;border-radius:12px">'+(msgs||[]).map(m=>'<p style="padding:7px;border-bottom:1px solid #ddd"><b>'+esc(m.sender_name||m.sender_type)+'</b>: '+esc(m.body)+'</p>').join('')+'</div><input id="zh-agent-name" placeholder="اسم الموظف" value="'+esc(conv.assigned_agent_name||'')+'" style="border:1px solid #ddd;padding:9px;margin:8px"><input id="zh-agent-reply" placeholder="اكتب ردك" style="border:1px solid #ddd;padding:9px;margin:8px"><button id="zh-agent-send">إرسال كموظف</button><button id="zh-agent-close">إنهاء المحادثة</button><button id="zh-agent-back">رجوع</button>';
    $('zh-agent-back').onclick=loadAdminConversations;
    $('zh-agent-send').onclick=async()=>{const user=await sessionUser();const name=$('zh-agent-name').value.trim()||'خدمة العملاء';await supabaseClient.from('support_conversations').update({status:'assigned',assigned_agent_id:user.id,assigned_agent_name:name}).eq('id',id);const {error}=await supabaseClient.from('support_messages').insert({conversation_id:id,sender_id:user.id,sender_type:'agent',sender_name:name,body:$('zh-agent-reply').value});if(error)alert('تعذر الإرسال: '+error.message);else openAgentConversation(id)};
    $('zh-agent-close').onclick=async()=>{await supabaseClient.from('support_conversations').update({status:'closed',closed_at:new Date().toISOString()}).eq('id',id);loadAdminConversations()};
  }
  async function exportRows(table,name){
    const {data,error}=await supabaseClient.from(table).select('*').limit(5000);if(error)return alert('التصدير غير مسموح: '+error.message);
    const rows=data||[];if(!rows.length)return alert('لا توجد بيانات للتصدير');
    const cols=[...new Set(rows.flatMap(r=>Object.keys(r)))];const csv='\ufeff'+[cols.join(','),...rows.map(r=>cols.map(k=>'"'+String(r[k]??'').replace(/"/g,'""')+'"').join(','))].join('\r\n');
    const blob=new Blob([csv],{type:'text/csv;charset=utf-8'});const a=document.createElement('a');a.href=URL.createObjectURL(blob);a.download=name;a.click();URL.revokeObjectURL(a.href);
  }
  async function init(){
    if(!await ready())return;renderShell();addProfileShortcut();
    const user=await sessionUser();if(user){const {data:p}=await supabaseClient.from('customer_profiles').select('full_name,avatar_path').eq('user_id',user.id).maybeSingle();if(p){$('zh-profile-name').textContent=p.full_name||user.email;$('zh-profile-card').style.display='block';if(p.avatar_path){const {data:s}=await supabaseClient.storage.from('customer-avatars').createSignedUrl(p.avatar_path,3600);if(s?.signedUrl)$('zh-avatar').src=s.signedUrl}}}
    const admin=state.currentAdmin;const staff=state.currentStaff||state.staffUser;
    if(admin||staff){const allowed=!!admin||!!(staff?.permissions||[]).some(p=>p==='support'||p==='customers');if(allowed){const b=document.createElement('button');b.textContent='دعم العملاء والتقارير';b.style.cssText='position:fixed;right:14px;top:70px;z-index:9995;background:#241c19;color:white;padding:10px 14px;border-radius:12px';b.onclick=showSupportAdmin;document.body.appendChild(b)}}
  }
  document.addEventListener('DOMContentLoaded',()=>setTimeout(init,800));
})();