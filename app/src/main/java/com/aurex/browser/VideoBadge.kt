package com.aurex.browser

import java.util.UUID

/** A download button on every <video>, in every frame. */
object VideoBadge {
    /** Known only to the injected script, so a page cannot start downloads by calling the bridge itself. */
    val token: String = UUID.randomUUID().toString()

    val JS: String by lazy {
        """
(function(){
if(window.__aurexBadge)return;window.__aurexBadge=1;
var B=window.AurexMedia,T='$token';
if(!B||!B.badgeOn)return;
var on=B.badgeOn.bind(B),pick=B.badgePick.bind(B);
var badges=new Map(),host=null,root=null,frame=0,at=0,enabled=false;
function isAd(v){return /(^|[\s_-])(ad|ads|advert|preroll|sponsor)([\s_-]|${'$'})/i.test(v.id+' '+v.className)||(v.duration>0&&v.duration<3);}
function src(v){
var l=[v.currentSrc,v.getAttribute('src')&&v.src];
v.querySelectorAll('source').forEach(function(s){if(s.getAttribute('src'))l.push(s.src);});
for(var i=0;i<l.length;i++){if(/^https?:/i.test(l[i]||''))return l[i];}
return '';
}
function grab(v,b){
if(b.busy)return;
function say(t){b.textContent=t;setTimeout(function(){b.textContent='\u2913 Download';},2000);}
var r=v.getBoundingClientRect(),el=document.elementFromPoint(r.left+r.width/2,r.top+r.height/2);
if(!el||!el.click){say('Play video first');return;}
b.busy=true;b.textContent='Loading\u2026';el.click();
var n=0,t=setInterval(function(){
var u=src(v);
if(!u&&++n<50)return;
clearInterval(t);b.busy=false;
if(!u){say('Play video first');return;}
function stop(){v.pause();}
v.addEventListener('playing',stop,{once:true});
setTimeout(function(){v.removeEventListener('playing',stop);},3000);
v.pause();b.textContent='\u2913 Download';pick(T,u,location.href);
},200);
}
function make(v){
var b=document.createElement('button');
b.type='button';b.textContent='\u2913 Download';
b.style.cssText='position:fixed;height:32px;padding:0 12px;border:0;border-radius:10px;background:#d1e4ff;color:#001d36;font:600 13px/1 system-ui,sans-serif;box-shadow:0 2px 8px #0006;pointer-events:auto';
b.addEventListener('click',function(e){e.preventDefault();e.stopPropagation();if(!e.isTrusted)return;var u=src(v);
if(!u&&!v.currentSrc&&v.querySelector('source[src=""]')){grab(v,b);return;}
pick(T,u,location.href);});
return b;
}
function draw(){
if(document.hidden||!document.documentElement)return;
var videos=document.querySelectorAll('video');
if(!videos.length&&!badges.size)return;
if(Date.now()-at>1000){at=Date.now();enabled=on();}var live=new Set();
if(enabled)videos.forEach(function(v){
var r=v.getBoundingClientRect();
if(r.width<120||r.height<70||isAd(v))return;
live.add(v);
if(!host){
host=document.createElement('div');
host.style.cssText='all:initial;position:fixed;left:0;top:0;width:0;height:0;z-index:2147483647';
root=host.attachShadow({mode:'closed'});
}
var b=badges.get(v);
if(!b){b=make(v);badges.set(v,b);root.appendChild(b);}
b.style.display=(r.bottom>20&&r.right>20&&r.top<innerHeight&&r.left<innerWidth)?'block':'none';
b.style.left=Math.max(r.left,0)+8+'px';
b.style.top=Math.max(r.top,0)+8+'px';
});
badges.forEach(function(b,v){if(!live.has(v)){b.remove();badges.delete(v);}});
if(host&&!host.isConnected)document.documentElement.appendChild(host);
}
function queue(){if(!frame)frame=requestAnimationFrame(function(){frame=0;draw();});}
setInterval(draw,800);
addEventListener('scroll',queue,{passive:true,capture:true});
addEventListener('resize',queue,{passive:true});
})();
"""
    }
}
