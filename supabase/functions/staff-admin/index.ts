// Supabase Edge Function: staff-admin
import { createClient } from "https://esm.sh/@supabase/supabase-js@2";
const cors = {"Access-Control-Allow-Origin":"*","Access-Control-Allow-Headers":"authorization, x-client-info, apikey, content-type","Access-Control-Allow-Methods":"POST, OPTIONS"};
const reply=(body:unknown,status=200)=>new Response(JSON.stringify(body),{status,headers:{...cors,"Content-Type":"application/json"}});
const hex=(b:Uint8Array)=>Array.from(b).map(x=>x.toString(16).padStart(2,"0")).join("");
async function hashPin(pin:string,salt:string){const key=await crypto.subtle.importKey("raw",new TextEncoder().encode(pin),"PBKDF2",false,["deriveBits"]);const bits=await crypto.subtle.deriveBits({name:"PBKDF2",salt:new TextEncoder().encode(salt),iterations:120000,hash:"SHA-256"},key,256);return hex(new Uint8Array(bits));}
function randomHex(n=32){const b=new Uint8Array(n);crypto.getRandomValues(b);return hex(b);}
Deno.serve(async(req)=>{
 if(req.method==="OPTIONS")return new Response("ok",{headers:cors});
 if(req.method!=="POST")return reply({error:"Method not allowed"},405);
 const url=Deno.env.get("SUPABASE_URL")!,anon=Deno.env.get("SUPABASE_ANON_KEY")!,serviceKey=Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
 const authHeader=req.headers.get("Authorization")||"";
 if(!authHeader.startsWith("Bearer "))return reply({error:"Unauthorized"},401);
 const caller=createClient(url,anon,{global:{headers:{Authorization:authHeader}}});
 const {data:{user},error:userError}=await caller.auth.getUser();
 if(userError||!user)return reply({error:"Unauthorized"},401);
 const {data:isOwner,error:ownerError}=await caller.rpc("is_admin");
 if(ownerError||isOwner!==true||user.email?.toLowerCase()!=="medoatlm83@gmail.com")return reply({error:"Owner access required"},403);
 const admin=createClient(url,serviceKey,{auth:{persistSession:false,autoRefreshToken:false}});
 try{
  const body=await req.json();
  if(body.action==="create"){
   const username=String(body.username||"").trim(),slug=username.toLowerCase().replace(/[^a-z0-9._-]+/g,"-").replace(/^-+|-+$/g,"");
   const email=slug? `staff-${slug}@staff.zahya.com`:"",pin=String(body.pin||"");
   const permissions=Array.isArray(body.permissions)?body.permissions.filter((p:unknown)=>["orders","products","promos","messaging","branding","social"].includes(String(p))):[];
   if(!username||!slug||slug.length<3||!/^[0-9]{4}$/.test(pin))return reply({error:"Use an English username of at least 3 characters and a 4-digit temporary PIN."},400);
   const {data,error}=await admin.auth.admin.createUser({email,password:randomHex(32),email_confirm:true});
   if(error||!data.user)return reply({error:error?.message||"Could not create user."},400);
   const salt=randomHex(16),pin_hash=await hashPin(pin,salt);
   const {error:profileError}=await admin.from("staff_profiles").insert({user_id:data.user.id,username,email,permissions,must_change_password:true,pin_login_enabled:true,active:true});
   if(profileError){await admin.auth.admin.deleteUser(data.user.id);return reply({error:profileError.message},400);}
   const {error:pinError}=await admin.rpc("staff_pin_upsert",{p_user_id:data.user.id,p_salt:salt,p_pin_hash:pin_hash,p_failed_attempts:0,p_locked_until:null});
   if(pinError){await admin.auth.admin.deleteUser(data.user.id);return reply({error:pinError.message},400);}
   return reply({ok:true,user_id:data.user.id});
  }
  const userId=String(body.user_id||"");if(!userId)return reply({error:"Missing user_id"},400);
  if(body.action==="reset_password"){
   const pin=String(body.pin||"");if(!/^[0-9]{4}$/.test(pin))return reply({error:"Temporary PIN must be exactly 4 digits."},400);
   const {error}=await admin.auth.admin.updateUserById(userId,{password:randomHex(32)});if(error)return reply({error:error.message},400);
   const salt=randomHex(16),pin_hash=await hashPin(pin,salt);
   const {error:pinError}=await admin.rpc("staff_pin_upsert",{p_user_id:userId,p_salt:salt,p_pin_hash:pin_hash,p_failed_attempts:0,p_locked_until:null});
   if(pinError)return reply({error:pinError.message},400);
   const {error:profileError}=await admin.from("staff_profiles").update({must_change_password:true,pin_login_enabled:true,updated_at:new Date().toISOString()}).eq("user_id",userId);
   if(profileError)return reply({error:profileError.message},400);
   return reply({ok:true});
  }
  if(body.action==="delete"){const {error}=await admin.auth.admin.deleteUser(userId);if(error)return reply({error:error.message},400);return reply({ok:true});}
  return reply({error:"Unknown action"},400);
 }catch(error){return reply({error:error instanceof Error?error.message:"Unexpected error"},500);}
});