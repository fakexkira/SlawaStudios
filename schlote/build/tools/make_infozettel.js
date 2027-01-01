// infozettel.html -> ../Infozettel.pdf
const {chromium}=require('playwright'),path=require('path');(async()=>{const b=await chromium.launch(),p=await b.newPage();
await p.goto('file://'+path.resolve(__dirname,'../infozettel.html'));await p.evaluate(()=>document.fonts.ready);
await p.pdf({path:path.resolve(__dirname,'../../Infozettel.pdf'),printBackground:true,preferCSSPageSize:true,displayHeaderFooter:true,headerTemplate:'<i></i>',
footerTemplate:'<div style="width:100%;text-align:center;font:7pt monospace;color:#6b6457">Infozettel · Im Schatten der Schlote · <span class="pageNumber"></span>/<span class="totalPages"></span></div>'});await b.close()})()
