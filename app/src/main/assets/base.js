const $=id=>document.getElementById(id);
const room=document.body.dataset.room;
let state;
function send(action,arg=''){window.Space.send(room,action,String(arg))}
function update(encoded){
  state=JSON.parse(decodeURIComponent(Array.from(atob(encoded),c=>'%'+('0'+c.charCodeAt(0).toString(16)).slice(-2)).join('')));
  const theme=state[room].widget;
  document.body.style.setProperty('--accent',theme.accent);
  document.body.style.setProperty('--bg',theme.background);
  render(state[room]);
}
$('back').onclick=()=>send('close');
