#!/usr/bin/env python3
"""Sinh một file JSON quan hệ lớn, xác định bằng seed; chỉ chứa dữ liệu giả để kiểm thử.
Không truy cập DB, không đọc khóa API hoặc khóa mã hóa. Importer Java mã hóa khi nạp.
"""
from pathlib import Path
from datetime import date,datetime,timedelta,time,timezone
from collections import defaultdict,Counter
import argparse,json,random,hashlib,base64
ROOT=Path(__file__).resolve().parents[1]
VN=timezone(timedelta(hours=7));BASE=10_000_000
AIRPORTS={'HAN':'Hà Nội','SGN':'TP. Hồ Chí Minh','DAD':'Đà Nẵng','PQC':'Phú Quốc','DLI':'Đà Lạt','HUI':'Huế','CXR':'Nha Trang','UIH':'Quy Nhơn','VCA':'Cần Thơ','HPH':'Hải Phòng','VDO':'Vân Đồn','VDH':'Đồng Hới','BMV':'Buôn Ma Thuột','VCL':'Chu Lai'}
DESTINATIONS=[
 ('hanoi','Hà Nội','HAN','21.0285,105.8542',['Văn hóa','Ẩm thực'],'Hồ Hoàn Kiếm và những con phố cổ','hanoi','Dạo hồ Hoàn Kiếm và cầu Thê Húc','Ghé Văn Miếu, thưởng thức phở và cà phê trứng'),
 ('saigon','TP. Hồ Chí Minh','SGN','10.7769,106.7009',['Thành phố','Ẩm thực'],'Sài Gòn bên dòng sông rực rỡ','saigon','Dạo bến Bạch Đằng và phố đi bộ Nguyễn Huệ','Ghé bảo tàng, chợ Bến Thành và quán ăn địa phương'),
 ('danang','Đà Nẵng','DAD','16.0544,108.2022',['Biển','Gia đình'],'Mỹ Khê, Sơn Trà và nhịp sống ven sông','existing-danang','Dạo biển Mỹ Khê, ngắm cầu Rồng từ bờ sông','Khám phá Sơn Trà và thưởng thức mì Quảng'),
 ('hoian','Hội An','DAD','15.8801,108.3380',['Văn hóa','Cặp đôi'],'Phố cổ lên đèn, chậm lại bên sông Hoài','hoian','Bay tới Đà Nẵng, đi đường bộ tới Hội An rồi dạo phố cổ','Thăm làng rau Trà Quế, ghé biển An Bàng và thưởng thức cao lầu'),
 ('hue','Huế','HUI','16.4637,107.5909',['Văn hóa','Ẩm thực'],'Đại Nội và một chiều sông Hương','hue','Tham quan Đại Nội và các không gian di sản','Dạo bên sông Hương, thử bún bò và món Huế'),
 ('nhatrang','Nha Trang','CXR','12.2388,109.1967',['Biển','Gia đình'],'Một khoảng trời xanh bên vịnh Nha Trang','nhatrang','Bay tới Cam Ranh, di chuyển về Nha Trang, nghỉ bên biển','Ghé tháp Bà, dạo bờ biển và khám phá ẩm thực'),
 ('quynhon','Quy Nhơn','UIH','13.7820,109.2196',['Biển','Thiên nhiên'],'Kỳ Co và những con đường bên biển','quynhon','Bay tới Phù Cát, di chuyển về Quy Nhơn và dạo biển','Khám phá Kỳ Co nếu thời tiết phù hợp, ghé Eo Gió'),
 ('phuquoc','Phú Quốc','PQC','10.2289,103.9572',['Biển','Cặp đôi'],'Hoàng hôn trên đảo ngọc','existing-phuquoc','Nhận phòng, đi dạo biển và ngắm hoàng hôn','Tự do khám phá đảo, chọn trải nghiệm biển phù hợp thời tiết'),
 ('dalat','Đà Lạt','DLI','11.9404,108.4583',['Thiên nhiên','Cặp đôi'],'Một sớm giữa hồ và đồi thông','existing-dalat','Bay tới Liên Khương, di chuyển lên Đà Lạt, dạo hồ Xuân Hương','Ghé vườn hoa, quán cà phê và những khoảng xanh'),
 ('cantho','Cần Thơ','VCA','10.0452,105.7469',['Văn hóa','Ẩm thực'],'Sớm mai trên chợ nổi Cái Răng','cantho','Dạo bến Ninh Kiều và thưởng thức món miền Tây','Khởi hành sớm tới chợ nổi Cái Răng, ghé vườn trái cây'),
 ('halong','Hạ Long','VDO','20.9101,107.1839',['Thiên nhiên','Gia đình'],'Giữa những đảo đá và mặt nước xanh','halong','Bay tới Vân Đồn, đi đường bộ về Hạ Long, nghỉ ven vịnh','Chọn hành trình khám phá vịnh phù hợp điều kiện thời tiết'),
 ('ninhbinh','Ninh Bình','HAN','20.2506,105.9745',['Thiên nhiên','Văn hóa'],'Thuyền chậm giữa non nước Tràng An','ninhbinh','Bay tới Nội Bài, di chuyển đường bộ đến Ninh Bình','Trải nghiệm thuyền Tràng An và ghé không gian di sản Hoa Lư'),
 ('sapa','Sa Pa','HAN','22.3364,103.8438',['Thiên nhiên','Cặp đôi'],'Ruộng bậc thang và những bản làng','sapa','Bay tới Nội Bài, di chuyển đường bộ tới Sa Pa; dành thời gian nghỉ sau hành trình','Khám phá bản làng với người hướng dẫn địa phương và ngắm ruộng bậc thang'),
 ('phongnha','Phong Nha','VDH','17.5918,106.2835',['Thiên nhiên','Khám phá'],'Sông Son và miền hang động Quảng Bình','phongnha','Bay tới Đồng Hới, di chuyển tới Phong Nha, nghỉ bên sông Son','Chọn trải nghiệm động Phong Nha phù hợp sức khỏe và điều kiện địa phương'),
]
PNG='data:image/png;base64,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'
def month_shift(d,n):
 y,m=divmod(d.year*12+d.month-1+n,12);return date(y,m+1,1)
def at(day,h=9,m=0):return datetime.combine(day,time(h,m),VN)
def iso(v):return v.isoformat() if hasattr(v,'isoformat') else v

def generate(anchor:date):
 rng=random.Random(20261007);tables=defaultdict(list);next_id=defaultdict(lambda:BASE)
 def row(table,**v):
  if table not in ('driver_profiles','holiday_packages','flight_seats','passenger_seats','flight_tickets'):
   next_id[table]+=1;v={'id':next_id[table],**v}
  stored={k:iso(x) for k,x in v.items()};tables[table].append(stored);return stored
 names=['Nguyễn Minh Anh','Trần Đức Huy','Lê Thu Hà','Phạm Gia Bảo','Hoàng Ngọc Linh','Đỗ Quang Minh','Vũ Thanh Mai','Bùi Hải Nam','Đặng Tuấn Kiệt','Đinh Khánh Vy','Lý Minh Đức','Mai Phương Thảo']
 customers=[]
 start=month_shift(anchor,-6);end=month_shift(anchor,7)-timedelta(days=1);cutoff=at(anchor,12)
 for i in range(400):
  created=start+timedelta(days=(i*7)%max(1,(anchor-start).days))
  u=row('app_users',display_name=('Khách kiểm thử dữ liệu lớn' if i==0 else names[i%len(names)]+f' {i+1:03d}'),email=f'bulk{i+1:03d}@aerova.demo',password_hash='UserDemo123!',role='USER',enabled=True,phone=f'0900{i+1:06d}',created_at=at(created,8));customers.append(u)
 def eligible_customer(preferred,created):
  if datetime.fromisoformat(preferred['created_at'])<=created:return preferred
  available=[u for u in customers if datetime.fromisoformat(u['created_at'])<=created]
  return available[(preferred['id']-BASE)%len(available)]
 def image(slug):return {'existing-danang':'/holidays/danang-beach.jpg','existing-phuquoc':'/holidays/phuquoc-beach.jpg','existing-dalat':'/holidays/dalat.jpg'}.get(slug,'/holidays/vietnam/'+slug+'.jpg')
 packages=[]
 variants=[('weekend','Cuối tuần',2,650000,350000),('discovery','Khám phá',3,1100000,650000),('slow','Nghỉ dài ngày',5,1900000,1000000)]
 for idx,(slug,city,airport,coords,tags,title,photo,first,explore) in enumerate(DESTINATIONS):
  for key,label,nights,rate,discount in variants:
   if slug in ('sapa','phongnha') and nights==2:nights=3
   package={'id':'vn-'+slug+'-'+key,'city':city,'airport':airport,'title':title+' · '+label.lower(),'short':title,'nights':nights,'image':image(photo),'gallery':[image(photo)],'tags':list(dict.fromkeys(tags+[label])),'stay':f'Nơi lưu trú mẫu tại {city}','stayNote':'Tên lưu trú và dịch vụ giả định để kiểm thử; ảnh chụp địa danh thật','roomRate':rate+(idx%4)*150000,'flights':{'HAN':1400000+(idx%6)*180000,'SGN':1100000+(idx%7)*170000},'discount':discount,'roomUpgrade':250000+(idx%5)*100000,'transfer':300000+(idx%5)*100000,'accent':'HÀNH TRÌNH VIỆT NAM','description':f'{nights+1} ngày {nights} đêm khám phá {city}. {first}. {explore}. Giá vé, nơi lưu trú, phương tiện và dịch vụ là giả định để kiểm thử, không phải lịch khai thác hay báo giá thật. Chặng đường bộ sau sân bay được mô tả trong lịch trình.','coords':coords,'itinerary':[first]+[explore if k==0 else f'Ngày {k+2}: tự do khám phá {city}, thưởng thức ẩm thực và nghỉ ngơi theo nhu cầu.' for k in range(nights-1)]+[f'Ăn sáng, trả phòng, di chuyển về sân bay {airport} và trở về.'],'enabled':True}
   row('holiday_packages',id=package['id'],payload=package,enabled=True);packages.append(package)
 # Hai hub khứ hồi tới 12 sân bay, thêm chặng liên vùng; lịch giả định đều có chiều về.
 routes=[]
 for hub in ('HAN','SGN'):
  for dest in AIRPORTS:
   if dest==hub:continue
   if (hub,dest) not in routes:routes.append((hub,dest))
   if (dest,hub) not in routes:routes.append((dest,hub))
 for a,b in [('DAD','PQC'),('DAD','DLI'),('DAD','VCA')]:routes.extend([(a,b),(b,a)])
 index={};day=start;slots=[(5,40),(10,15),(15,25),(21,5)]
 while day<=end:
  for ri,(origin,dest) in enumerate(routes):
   duration=60+((ri*13)%100)
   if {origin,dest}=={'HAN','SGN'}:duration=130
   for si,(hour,minute) in enumerate(slots):
    departure=at(day,hour,(minute+ri*3)%60);arrival=departure+timedelta(minutes=duration)
    price=650000+(ri%9)*115000+(si%3)*90000+(180000 if day.weekday()>=4 else 0)+(150000 if day.month in (6,7,12,1) else 0)
    status='COMPLETED' if arrival<cutoff else ('DELAYED' if (ri+si+day.day)%37==0 else 'SCHEDULED')
    if (ri*7+si+day.day)%97==0:status='CANCELLED'
    f=row('flights',code=f'LD{ri+1:02d}{si+1}',origin=origin,destination=dest,departure=departure,arrival=arrival,price=price,business_price=(price*18//10),seats=120,status=status)
    index[(day,origin,dest,si)]=f
  day+=timedelta(days=1)
 allocated=defaultdict(list);booked_counter=0
 def make_booking(flights,customer,number,created,status='CONFIRMED',review=True):
  nonlocal booked_counter
  customer=eligible_customer(customer,created)
  booked_counter+=1;cab='BUSINESS' if booked_counter%7==0 else 'ECONOMY';total=sum((f['business_price'] if cab=='BUSINESS' else f['price'])*number for f in flights)
  order=row('booking_orders',user_id=customer['id'],pnr=f'LG{booked_counter:08d}',request_key=f'large-v1-order-{booked_counter}',request_hash=hashlib.sha256(f'large-v1-order-{booked_counter}'.encode()).hexdigest(),status=status,total=total,expires_at=created+timedelta(minutes=30),contact_name=customer['display_name'],contact_email=customer['email'],contact_phone=customer['phone'],ticket_token=hashlib.sha256(f'large-ticket-{booked_counter}'.encode()).hexdigest(),created_at=created,updated_at=created+timedelta(minutes=2))
  for p in range(number):row('booking_passengers',order_id=order['id'],passenger_index=p,full_name=customer['display_name'] if p==0 else names[(p+booked_counter)%len(names)],date_of_birth=date(1990+(p%12),5,12),gender='OTHER',document_encrypted=f'DEMO-PASSENGER-{order["id"]}-{p}')
  for f in flights:
   amount=(f['business_price'] if cab=='BUSINESS' else f['price'])*number
   b=row('flight_bookings',user_id=customer['id'],flight_id=f['id'],passengers=number,total=amount,status=status,request_key=f'large-v1-leg-{order["id"]}-{f["id"]}',order_id=order['id'],cabin=cab,created_at=created)
   if status=='CONFIRMED':
    seats=[f'{r}{c}' for r in (range(1,4) if cab=='BUSINESS' else range(4,21)) for c in 'ABCDEF' if f'{r}{c}' not in {x[0] for x in allocated[f['id']]}][:number]
    assert len(seats)==number
    allocated[f['id']].extend((s,order['id']) for s in seats);f['seats']-=number
    for p,s in enumerate(seats):row('passenger_seats',booking_id=b['id'],passenger_index=p,seat_code=s)
   if status in ('CONFIRMED','REFUNDED'):
    payment=row('payments',user_id=customer['id'],booking_id=b['id'],transfer_id=None,amount=amount,method=['DEMO_BANK','DEMO_CARD','DEMO_WALLET'][booked_counter%3],status='SUCCEEDED',reference=f'LD-FLIGHT-{b["id"]}',paid_at=created+timedelta(minutes=2))
    for p in range(number):row('flight_tickets',ticket_number=f'AV-LD-{b["id"]}-{p+1}',booking_id=b['id'],passenger_index=p,issued_at=created+timedelta(minutes=2))
    if status=='REFUNDED':row('payment_refunds',payment_id=payment['id'],amount=amount,fee=0,reference=f'LD-REFUND-{payment["id"]}',refunded_at=min(created+timedelta(days=3),cutoff-timedelta(hours=1)))
   if review and status=='CONFIRMED' and datetime.fromisoformat(f['arrival'])<cutoff and customer!=customers[0] and booked_counter%5!=0:
    rating=[5,4,5,3,4,5,2][(f['id']+booked_counter)%7]
    texts={5:['Đúng giờ, nhân viên hỗ trợ hành lý chu đáo.','Thủ tục gọn, ghế sạch và chuyến bay thoải mái.'],4:['Chuyến bay ổn, mong có thêm lựa chọn suất ăn.','Dịch vụ tốt, thông tin cổng lên máy bay nên rõ hơn.'],3:['Ghế ngồi chấp nhận được, thời gian chờ hơi lâu.','Trải nghiệm bình thường, cần cải thiện thông báo cho khách.'],2:['Khâu lên máy bay khá chậm, hướng dẫn chưa dễ hiểu.','Ghế hơi chật và hỗ trợ khách cần nhanh hơn.']}
    row('flight_reviews',booking_id=b['id'],flight_id=f['id'],user_id=customer['id'],rating=rating,comfort_rating=max(1,rating-(booked_counter%4==0)),comment=rng.choice(texts[rating]),public_comment=booked_counter%6!=0,created_at=min(datetime.fromisoformat(f['arrival'])+timedelta(hours=3),cutoff-timedelta(minutes=30)))
  row('booking_events',order_id=order['id'],event_type='CREATED',message='Đặt chỗ mẫu từ bộ dữ liệu Việt Nam lớn',created_at=created)
  row('booking_events',order_id=order['id'],event_type='PAID' if status=='CONFIRMED' else status,message='Trạng thái mẫu để kiểm tra lịch sử và thống kê',created_at=created+timedelta(minutes=2))
  return order
 # Lịch sử tăng/giảm nhẹ giữa các tháng, có mua lại và vé khứ hồi cùng mã đặt chỗ.
 day=start+timedelta(days=10)
 while day<anchor-timedelta(days=2):
  month_index=(day.year-start.year)*12+day.month-start.month
  count=12+month_index*2+(3 if day.weekday()>=4 else 0)
  for j in range(count):
   ri=0 if j%5==0 else (j*7+day.day)%len(routes);origin,dest=routes[ri];si=j%4;f=index[(day,origin,dest,si)]
   if f['status']=='CANCELLED':continue
   if f['seats']<12:continue
   legs=[f]
   if j%4==0 and day+timedelta(days=3)<anchor-timedelta(days=1):
    back=index.get((day+timedelta(days=3),dest,origin,(si+1)%4))
    if back and back['status']!='CANCELLED' and back['seats']>=12:legs.append(back)
   customer=customers[(day.day*17+j*13+month_index*9)%len(customers)]
   created=datetime.fromisoformat(f['departure'])-timedelta(days=1+(j%5),hours=2)
   status='REFUNDED' if booked_counter%23==22 else 'CANCELLED' if booked_counter%31==30 else 'CONFIRMED'
   make_booking(legs,customer,1+(j%3),created,status)
  day+=timedelta(days=1)
 # Một ít đơn đã trả tiền cho lịch tương lai; mọi đánh giá vẫn chỉ ở chuyến đã bay.
 for i in range(90):
  day=anchor+timedelta(days=3+i%45);origin,dest=routes[(i*3)%len(routes)];f=index[(day,origin,dest,i%4)]
  if f['status']!='CANCELLED':make_booking([f],customers[i%len(customers)],1+i%3,cutoff-timedelta(days=i%6,hours=2),review=False)
 # Primary account luôn có ít nhất một vé đã bay chưa đánh giá.
 f=index[(anchor-timedelta(days=4),'HAN','DAD',0)]
 if f['status']=='CANCELLED':f['status']='COMPLETED'
 primary=make_booking([f],customers[0],2,cutoff-timedelta(days=9),review=False)
 # Chỉ sinh đầy đủ sơ đồ cho những chuyến có booking; chuyến chưa đặt dùng cơ chế tạo ghế lười hiện có.
 for flight_id,seats in allocated.items():
  ownership=dict(seats)
  for seat,order in ownership.items():row('flight_seats',flight_id=flight_id,seat_code=seat,cabin='BUSINESS' if int(seat[:-1])<=3 else 'ECONOMY',blocked=False,order_id=order)
 # Combo giá giữ nguyên theo snapshot, hoàn tiền ghi đúng ngày; mỗi vùng có đủ social proof.
 holiday_count=0
 for pi,pkg in enumerate(packages):
  for mi in range(6):
   month=month_shift(anchor,-6+mi)
   for j in range(5+(mi//2)):
    departure=month+timedelta(days=8+j*2);adults=1+(j%6);rooms=(adults+1)//2;premium=j%4==0;transfer=j%3==0;origin='SGN' if pkg['airport']=='HAN' else ('HAN' if j%2==0 else 'SGN')
    if origin==pkg['airport']:origin='HAN' if origin=='SGN' else 'SGN'
    config={'origin':origin,'date':departure.isoformat(),'adults':adults,'rooms':rooms,'room':'premium' if premium else 'standard','transfer':transfer}
    airfare=(pkg['flights'][origin]+(250000 if departure.weekday() in (4,5) else 0))*adults;stay=(pkg['roomRate']+(pkg['roomUpgrade'] if premium else 0))*pkg['nights']*rooms;car=pkg['transfer']*((adults+2)//3) if transfer else 0;total=airfare+stay+car-pkg['discount'];holiday_count+=1;customer=customers[(pi*11+mi*31+j)%len(customers)]
    snapshot={'packageId':pkg['id'],'city':pkg['city'],'image':pkg['image'],'stay':pkg['stay'],'nights':pkg['nights'],'config':config,'total':total,'flights':airfare,'stayTotal':stay,'transferTotal':car,'discount':pkg['discount'],'packageVersion':0,'title':pkg['title'],'airport':pkg['airport'],'itinerary':pkg['itinerary'],'returnDate':(departure+timedelta(days=pkg['nights'])).isoformat()}
    created=at(departure-timedelta(days=5),10);customer=eligible_customer(customer,created);status='REFUNDED' if holiday_count%19==0 else 'CONFIRMED'
    order=row('holiday_orders',user_id=customer['id'],request_key=f'large-v1-holiday-{holiday_count}',request_payload={'packageId':pkg['id'],'config':config},package_id=pkg['id'],snapshot=snapshot,total=total,status=status,contact_name=customer['display_name'],contact_email=customer['email'],contact_phone=customer['phone'],departure_date=departure,expires_at=created+timedelta(minutes=30),created_at=created,updated_at=created+timedelta(minutes=2))
    row('holiday_payments',holiday_order_id=order['id'],user_id=customer['id'],amount=total,method=['DEMO_BANK','DEMO_CARD','DEMO_WALLET'][j%3],status='SUCCEEDED',reference=f'LD-HOLIDAY-{order["id"]}',paid_at=created+timedelta(minutes=2),refunded_at=at(departure-timedelta(days=1),11) if status=='REFUNDED' else None,refund_reference=f'LD-H-REFUND-{order["id"]}' if status=='REFUNDED' else None)
    row('holiday_order_events',order_id=order['id'],event_type='PAID',message='Combo mẫu đã thanh toán',created_at=created+timedelta(minutes=2))
    if status=='CONFIRMED' and customer!=customers[0] and j%5!=0:
     rating=[5,4,5,3,4,2,5][(pi+j)%7]
     comment={5:'Ảnh địa danh đẹp, lịch trình thoải mái và có thời gian khám phá.',4:'Chuyến đi tốt, nơi lưu trú ổn; mong mô tả chặng di chuyển rõ hơn.',3:'Trải nghiệm bình thường, thời gian tự do hơi ít.',2:'Khâu phối hợp lịch trình còn chậm, cần hỗ trợ khách nhanh hơn.'}[rating]
     row('holiday_reviews',order_id=order['id'],user_id=customer['id'],rating=rating,stay_rating=max(1,rating-(j%3==0)),comment=comment,created_at=at(departure+timedelta(days=pkg['nights']+1),14))
 # Thêm đơn hiện tại/tương lai để khách bulk001 có combo và tự thanh toán combo mới trong danh mục.
 for i in range(3):
  pkg=packages[i*3];departure=anchor+timedelta(days=10+i*7);config={'origin':'SGN' if pkg['airport']=='HAN' else 'HAN','date':departure.isoformat(),'adults':2,'rooms':1,'room':'standard','transfer':False};airfare=(pkg['flights'][config['origin']]+(250000 if departure.weekday() in (4,5) else 0))*2;stay=pkg['roomRate']*pkg['nights'];total=airfare+stay-pkg['discount'];snapshot={'packageId':pkg['id'],'city':pkg['city'],'image':pkg['image'],'stay':pkg['stay'],'nights':pkg['nights'],'config':config,'total':total,'flights':airfare,'stayTotal':stay,'transferTotal':0,'discount':pkg['discount'],'packageVersion':0,'title':pkg['title'],'airport':pkg['airport'],'itinerary':pkg['itinerary'],'returnDate':(departure+timedelta(days=pkg['nights'])).isoformat()};created=cutoff-timedelta(hours=3);u=customers[0]
  order=row('holiday_orders',user_id=u['id'],request_key=f'large-v1-future-holiday-{i}',request_payload={'packageId':pkg['id'],'config':config},package_id=pkg['id'],snapshot=snapshot,total=total,status='CONFIRMED',contact_name=u['display_name'],contact_email=u['email'],contact_phone=u['phone'],departure_date=departure,expires_at=created+timedelta(minutes=30),created_at=created,updated_at=created)
  row('holiday_payments',holiday_order_id=order['id'],user_id=u['id'],amount=total,method='DEMO_BANK',status='SUCCEEDED',reference=f'LD-HOLIDAY-{order["id"]}',paid_at=created+timedelta(minutes=2),refunded_at=None,refund_reference=None)
 driver_names=['Nguyễn Quốc Hùng','Trần Minh Khoa','Lê Hoàng Phúc','Phạm Thanh Sơn','Đỗ Hải Đăng','Vũ Đức Tài','Hoàng Minh Quân','Bùi Gia Khánh','Đặng Tuấn Anh','Nguyễn Thành Đạt','Lê Quốc Bảo','Trần Hải Nam','Phạm Văn Duy','Đinh Đức Long','Mai Văn Hòa','Nguyễn Minh Tâm','Lê Quang Huy','Trần Nhật Minh']
 area_routes={'HAN':('HAN_CAU_GIAY',28.5,'Cầu Giấy, Hà Nội','Sân bay Nội Bài'),'SGN':('SGN_QUAN_1',8,'Khu vực Quận 1, TP. Hồ Chí Minh','Sân bay Tân Sơn Nhất'),'DAD':('DAD_HAI_CHAU',5,'Hải Châu, Đà Nẵng','Sân bay Đà Nẵng'),'PQC':('PQC_DUONG_DONG',12,'Dương Đông, Phú Quốc','Sân bay Phú Quốc'),'DLI':('DLI_TRUNG_TAM',30,'Trung tâm Đà Lạt','Sân bay Liên Khương')}
 drivers=[];driver_guide=[]
 for i in range(18):
  region=list(area_routes)[(i//3)%5];tier=['LOW','MEDIUM','HIGH'][i%3] if i<15 else ['NEW','PENDING','PENDING'][i-15];status='PENDING' if tier=='PENDING' else 'APPROVED';email=f'driver.{region.lower()}.{tier.lower()}'+(f'.{i+1}' if tier=='PENDING' else '')+'@aerova.demo';u=row('app_users',display_name=driver_names[i]+' (mẫu)',email=email,password_hash='DriverDemo123!',role='USER',enabled=True,phone=f'090800{i+1:04d}',created_at=at(start,8))
  profile={'fullName':u['display_name'],'phone':u['phone'],'address':AIRPORTS[region]+' · địa chỉ mẫu','dateOfBirth':'1990-05-15','citizenId':f'000000{i+1:06d}','licenseNumber':f'DEMO-LARGE-{i+1:06d}','licenseClass':'B2','licenseExpiry':'2035-12-31','plateNumber':f'{30+i:02d}A-{100+i:03d}.45','vehicleBrand':'Toyota','vehicleModel':['Veloz','Innova','Innova Cross'][i%3],'vehicleColor':['Trắng','Bạc','Đen'][i%3],'vehicleType':'MPV','passengerCapacity':6,'serviceArea':region,'luggageCapacity':6,'hasChildSeat':True,'version':0,'profilePhoto':PNG,'citizenFront':PNG,'citizenBack':PNG,'licenseFront':PNG,'licenseBack':PNG,'vehiclePhoto':PNG}
  row('driver_profiles',user_id=u['id'],status=status,phone=u['phone'],vehicle_type='MPV',passenger_capacity=6,service_area=region,ready=status=='APPROVED',encrypted_payload=profile,submitted_at=at(start,10),reviewed_at=at(start+timedelta(days=1),9) if status=='APPROVED' else None,reviewed_by=None)
  public={k:profile[k] for k in ['phone','plateNumber','vehicleBrand','vehicleModel','vehicleColor','vehicleType','passengerCapacity','profilePhoto']};public.update(name=u['display_name'],citizenIdMasked='000***'+profile['citizenId'][-2:])
  drivers.append((u,profile,public,tier));driver_guide.append({'name':u['display_name'],'email':email,'region':AIRPORTS[region],'tier':tier,'password':'DriverDemo123!'})
  if tier=='PENDING':continue
  for mi in range(7):
   if tier=='NEW' and mi<6:continue
   month=month_shift(anchor,-6+mi);limit=2 if tier=='NEW' else (16 if mi<6 else (12 if tier=='LOW' else 8))
   for j in range(limit):
    day=month+timedelta(days=(3+j//2) if mi<6 else j//2)
    if day>=anchor:continue
    pickup=at(day,7 if j%2==0 else 14);route,km,city_addr,airport_name=area_routes[region];child=j%4==0;extra=j%5==0;airport_fee=100000 if region in ('HAN','SGN') else 50000 if region=='DAD' else 80000;price=round(km*18000)+airport_fee+(50000 if child else 0)+(100000 if extra else 0);customer=eligible_customer(customers[(i*23+mi*19+j*7)%len(customers)],pickup-timedelta(days=2));fare={'distanceKm':km,'perKm':18000,'distanceFare':round(km*18000),'childSeatFee':50000 if child else 0,'luggageFee':100000 if extra else 0,'airportFee':airport_fee,'routeName':city_addr.split(',')[0],'rateVersion':0,'distanceSource':'DEMO_ROUTE_TABLE','base':round(km*18000),'total':price,'basis':'Khoảng cách tuyến mẫu; không phải định tuyến GPS trực tiếp'}
    t=row('transfer_requests',customer_id=customer['id'],driver_id=u['id'],direction='TO_AIRPORT' if j%2==0 else 'FROM_AIRPORT',airport=region,pickup_region=region,route_id=route,distance_km=km,fare_snapshot=fare,pickup_date=day,pickup_time=pickup.time().replace(tzinfo=None),pickup_address=city_addr if j%2==0 else airport_name,dropoff_address=airport_name if j%2==0 else city_addr,passengers=1+j%4,large_luggage=5 if extra else 1,small_luggage=1,vehicle_type='MPV',contact_name=customer['display_name'],contact_phone=customer['phone'],child_seat=child,note='Chuyến mẫu kiểm thử AI và phân vùng',price=price,status='COMPLETED',pickup_code_hash='legacy-code-unused-large-demo',created_at=pickup-timedelta(days=2),accepted_at=pickup-timedelta(days=1),updated_at=pickup+timedelta(hours=1),driver_snapshot=public)
    payment=row('payments',user_id=customer['id'],booking_id=None,transfer_id=t['id'],amount=price,method=['DEMO_BANK','DEMO_CARD','DEMO_WALLET'][j%3],status='SUCCEEDED',reference=f'LD-TRANSFER-{t["id"]}',paid_at=pickup+timedelta(hours=1))
    if mi<6 and j%11==10:row('payment_refunds',payment_id=payment['id'],amount=price//4,fee=0,reference=f'LD-T-REFUND-{t["id"]}',refunded_at=pickup+timedelta(days=2))
    rating={'LOW':[1,2,2,3,1,2],'MEDIUM':[3,3,4,3,4,3],'HIGH':[5,5,4,5,5,5],'NEW':[2,5]}[tier][j%len({'LOW':[1,2,2,3,1,2],'MEDIUM':[3,3,4,3,4,3],'HIGH':[5,5,4,5,5,5],'NEW':[2,5]}[tier])]
    comments={1:['Đến muộn khoảng 20 phút, thông báo điểm đón chưa rõ.','Thái độ trao đổi chưa tốt, khách phải gọi nhiều lần.'],2:['Xe chưa sạch và tài xế báo điểm đón khá muộn.','Đón chậm khoảng 15 phút, cần chủ động cập nhật tình trạng xe.'],3:['Chuyến đi bình thường, nên chỉ dẫn nơi gặp rõ hơn.','Tài xế đúng tuyến nhưng giao tiếp với khách còn ít.'],4:['Lái xe an toàn, hỗ trợ hành lý, có thể cập nhật giờ đến sớm hơn.','Xe sạch, tài xế lịch sự; thời gian chờ vẫn cải thiện được.'],5:['Đúng giờ, xe sạch, lái an toàn và hỗ trợ hành lý tận tình.','Chủ động nhắn nơi gặp, phục vụ lịch sự và chu đáo.']}
    if customer!=customers[0]:row('trip_reviews',transfer_id=t['id'],customer_id=customer['id'],driver_id=u['id'],driver_rating=rating,quality_rating=max(1,rating-(j%4==0)),comment=rng.choice(comments[rating]),created_at=pickup+timedelta(hours=2))
    for event,ts in [('ACCEPTED',pickup-timedelta(days=1)),('COMPLETED',pickup+timedelta(hours=1))]:row('driver_activity',driver_id=u['id'],transfer_id=t['id'],event_type=event,message='Sự kiện chuyến xe mẫu để kiểm tra lịch sử',created_at=ts)
 # Mỗi vùng có đơn mở, không gán tài xế để thử nhận đúng vùng; ngày cách nhau giữ được lịch 3 giờ.
 for ri,(region,(route,km,address,airport_name)) in enumerate(area_routes.items()):
  for j in range(4):
   day=anchor+timedelta(days=2+j);u=customers[0];airport_fee=100000 if region in ('HAN','SGN') else 50000 if region=='DAD' else 80000;price=round(km*18000)+airport_fee
   row('transfer_requests',customer_id=u['id'],driver_id=None,direction='TO_AIRPORT',airport=region,pickup_region=region,route_id=route,distance_km=km,fare_snapshot={'distanceKm':km,'perKm':18000,'distanceFare':round(km*18000),'airportFee':airport_fee,'childSeatFee':0,'luggageFee':0,'routeName':address.split(',')[0],'rateVersion':0,'distanceSource':'DEMO_ROUTE_TABLE','total':price},pickup_date=day,pickup_time=time(9+ri,0),pickup_address=address,dropoff_address=airport_name,passengers=2,large_luggage=1,small_luggage=1,vehicle_type='MPV',contact_name=u['display_name'],contact_phone=u['phone'],child_seat=False,note='Đơn mở mẫu: chỉ tài xế đúng vùng/loại xe nhận được',price=price,status='WAITING_DRIVER',pickup_code_hash='legacy-code-unused-large-demo',created_at=cutoff-timedelta(hours=1),accepted_at=None,updated_at=cutoff-timedelta(hours=1),driver_snapshot=None)
 counts={k:len(v) for k,v in tables.items()}
 manifest={'dataset':'aerova-vietnam-large-v1','schemaVersion':1,'anchorDate':anchor.isoformat(),'flightFrom':start.isoformat(),'flightTo':end.isoformat(),'timezone':'Asia/Ho_Chi_Minh','synthetic':True,'seed':20261007,'airports':AIRPORTS,'routeCount':len(routes),'slotsPerDay':4,'counts':counts,'initializedSeatRows':len(allocated)*120,'drivers':driver_guide,'primaryUser':{'email':customers[0]['email'],'password':'UserDemo123!','reviewablePnr':primary['pnr']},'notes':['Lịch bay, giá, nơi lưu trú, tài khoản, giấy tờ, thanh toán và đánh giá đều giả định để kiểm thử.','Ảnh địa danh là ảnh chụp thật; nguồn và giấy phép trong frontend/public/holidays/vietnam/CREDITS.json.','Chuyến chưa có booking tạo sơ đồ ghế theo cơ chế lười của hệ thống; các chuyến có booking có đủ 120 ghế.','Importer chỉ chèn thêm; khóa trùng gây rollback thay vì ghi đè dữ liệu người dùng.']}
 ordered=['app_users','holiday_packages','driver_profiles','flights','booking_orders','flight_bookings','booking_passengers','flight_seats','passenger_seats','flight_tickets','payments','payment_refunds','booking_events','flight_reviews','holiday_orders','holiday_payments','holiday_order_events','holiday_reviews','transfer_requests','trip_reviews','driver_activity']
 # Payments có FK xe; cần đưa transfer_requests lên trước sổ thanh toán.
 ordered.remove('transfer_requests');ordered.insert(ordered.index('payments'),'transfer_requests')
 return {'manifest':manifest,'tables':{key:tables[key] for key in ordered}}

def main():
 p=argparse.ArgumentParser();p.add_argument('--anchor',default='2026-10-07');p.add_argument('--output',type=Path,default=ROOT/'backend/src/main/resources/demo/aerova-vietnam-large.json');args=p.parse_args();dataset=generate(date.fromisoformat(args.anchor));args.output.parent.mkdir(parents=True,exist_ok=True)
 temporary=args.output.with_suffix('.json.tmp')
 with temporary.open('w',encoding='utf-8') as f:json.dump(dataset,f,ensure_ascii=False,separators=(',',':'))
 temporary.replace(args.output)
 (ROOT/'database/large-demo-manifest.json').write_text(json.dumps(dataset['manifest'],ensure_ascii=False,indent=2),encoding='utf-8')
 print(json.dumps({'file':str(args.output),'size':args.output.stat().st_size,**dataset['manifest']['counts']},ensure_ascii=False))
if __name__=='__main__':main()
