import json, os, time, threading, urllib.request, hmac, hashlib
from decimal import Decimal
from http.server import BaseHTTPRequestHandler, HTTPServer
TYPE=os.getenv('BILLER_TYPE','ELECTROCO'); PORT=int(os.getenv('PORT','8091')); records={}
class H(BaseHTTPRequestHandler):
 def send(self,code,obj,kind='application/json'):
  data=obj.encode() if isinstance(obj,str) else json.dumps(obj).encode(); self.send_response(code); self.send_header('Content-Type',kind); self.send_header('Content-Length',str(len(data))); self.end_headers(); self.wfile.write(data)
 def do_POST(self):
  raw=self.rfile.read(int(self.headers.get('Content-Length',0))); body=raw.decode(errors='replace')
  if TYPE=='AQUACO':
   import re
   ref=re.search(r'<ClientReference>(.*?)</ClientReference>',body); ref=ref.group(1) if ref else 'unknown'; amount=re.search(r'<PaidAmount>(.*?)</PaidAmount>',body); amount=Decimal(amount.group(1)) if amount else Decimal("0"); time.sleep(3); status='FAILED' if amount>Decimal(os.getenv('AQUACO_BILL_AMOUNT','350.00')) else 'SUCCESS'; code='AQUACO_LIMIT' if status=='FAILED' else ''; message='Amount exceeds AquaCo limit' if status=='FAILED' else ''; records[ref]={'status':status,'billerReference':ref,'reasonCode':code,'reasonMessage':message}; self.send(200,'<PaymentResponse><status>'+status+'</status><billerReference>'+ref+'</billerReference><reasonCode>'+code+'</reasonCode><reasonMessage>'+message+'</reasonMessage></PaymentResponse>','text/xml'); return
  data=json.loads(body or '{}'); ref=data.get('reference') or data.get('paymentRef') or 'unknown'
  if self.path.startswith('/v2/'):
   payload=str(data.get('paymentRef',''))+':'+str(data.get('amountPiasters',''))
   expected=hmac.new(os.getenv('ELECTROCO_SIGNING_SECRET','local-demo-secret').encode(),payload.encode(),hashlib.sha256).hexdigest()
   if not hmac.compare_digest(expected,self.headers.get('X-PayLink-Signature','')): self.send(401,{'status':'FAILED','reasonCode':'BAD_SIGNATURE'}); return
  if TYPE=='TOPUPNET':
   records[ref]={'status':'PENDING','billerReference':'TU-'+ref}; callback=data.get('callbackUrl')
   def later():
    time.sleep(float(os.getenv('TOPUPNET_CALLBACK_DELAY_SECONDS','60')))
    if callback:
     req=urllib.request.Request(callback,data=json.dumps({'outcome':'SUCCESS','billerReference':'TU-'+ref,'reasonCode':'','reasonMessage':''}).encode(),headers={'Content-Type':'application/json','X-Callback-Secret':os.getenv('CALLBACK_SECRET','')},method='POST')
     try: urllib.request.urlopen(req,timeout=4).read()
     except Exception: pass
    records[ref]['status']='SUCCESS'
   threading.Thread(target=later,daemon=True).start(); self.send(202,{'status':'ACCEPTED','billerReference':'TU-'+ref}); return
  records[ref]={'status':'SUCCESS','billerReference':ref}; self.send(200,records[ref])
 def do_GET(self):
  from urllib.parse import urlparse,parse_qs
  parsed=urlparse(self.path); query=parse_qs(parsed.query)
  if parsed.path in ('/inquiry','/v2/inquiry','/soap/inquiry'):
   if TYPE=='AQUACO': time.sleep(3)
   customer=query.get('customerReference',[''])[0]; service=query.get('serviceCode',[''])[0]
   if not customer: self.send(400,{'error':'customerReference is required'}); return
   # Deterministic demo amount, overridable for test scenarios via query string.
   amount=Decimal(os.getenv('AQUACO_BILL_AMOUNT','350.00')) if TYPE=='AQUACO' else Decimal(query.get('amount',['350.00'])[0])
   if parsed.path=='/v2/inquiry':
    payload=customer+':'+service
    expected=hmac.new(os.getenv('ELECTROCO_SIGNING_SECRET','local-demo-secret').encode(),payload.encode(),hashlib.sha256).hexdigest()
    if not hmac.compare_digest(expected,self.headers.get('X-PayLink-Signature','')): self.send(401,{'status':'FAILED','reasonCode':'BAD_SIGNATURE'}); return
    self.send(200,{'amountPiasters':int(amount*100),'billReference':customer,'description':'Electricity bill'}); return
   if TYPE=='AQUACO' or parsed.path=='/soap/inquiry':
    self.send(200,'<InquiryResponse><DueAmount>'+str(amount)+'</DueAmount><BillReference>'+customer+'</BillReference><Description>Water bill</Description></InquiryResponse>','text/xml')
   else: self.send(200,{'amount':str(amount),'billReference':customer,'description':'Electricity bill'})
   return
  ref=parsed.path.rsplit('/',1)[-1]
  if self.path.startswith('/v2/'):
   expected=hmac.new(os.getenv('ELECTROCO_SIGNING_SECRET','local-demo-secret').encode(),(ref+':STATUS').encode(),hashlib.sha256).hexdigest()
   if not hmac.compare_digest(expected,self.headers.get('X-PayLink-Signature','')): self.send(401,{'status':'FAILED','reasonCode':'BAD_SIGNATURE'}); return
  rec=records.get(ref,{'status':'UNKNOWN','billerReference':ref})
  if TYPE=='AQUACO': self.send(200,'<PaymentResponse><status>'+rec['status']+'</status><billerReference>'+rec.get('billerReference',ref)+'</billerReference><reasonCode>'+rec.get('reasonCode','')+'</reasonCode><reasonMessage>'+rec.get('reasonMessage','')+'</reasonMessage></PaymentResponse>','text/xml')
  else: self.send(200,rec)
 def log_message(self,*a): pass
HTTPServer(('0.0.0.0',PORT),H).serve_forever()
