"""Create clearly synthetic local fixtures for document-intake device testing."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
from reportlab.pdfgen import canvas

ROOT=Path(__file__).resolve().parents[2]
OUT=ROOT/'tmp/device-fixtures'
OUT.mkdir(parents=True,exist_ok=True)

def image(name,lines):
    target=OUT/f'{name}.png'
    picture=Image.new('RGB',(1400,900),'white')
    draw=ImageDraw.Draw(picture)
    draw.rectangle((25,25,1375,875),outline='#245a46',width=6)
    fonts=[Path(r'C:\Windows\Fonts\arialbd.ttf'),Path('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf')]
    font_path=next((path for path in fonts if path.is_file()),None)
    y=80
    for line in lines:
        font=ImageFont.truetype(str(font_path),42) if font_path else ImageFont.load_default(size=42)
        draw.text((90,y),line,font=font,fill='black')
        y+=105
    picture.save(target)
    return target

image('digilocker-aadhaar',[
    'DigiLocker Issued Document',
    'Unique Identification Authority of India',
    'Name: Ravi Kumar',
    'DOB: 01/02/1980',
    'Aadhaar No: 1234 5678 9012',
    'SYNTHETIC TEST - NOT A REAL ID',
])
image('masked-aadhaar',[
    'DigiLocker Issued Document',
    'Unique Identification Authority of India',
    'Name: Ravi Kumar',
    'DOB: 01/02/1980',
    'Masked Aadhaar: XXXX XXXX 9012',
    'SYNTHETIC TEST - NOT A REAL ID',
])
image('driving-licence',[
    'DRIVING LICENCE',
    'DL No: TN 01 2020 1234567',
    'Name: Ravi Kumar',
    'Date of Birth: 01/02/1980',
    'SYNTHETIC TEST - NOT A REAL ID',
])
image('voter-card',[
    'ELECTOR PHOTO IDENTITY CARD',
    'EPIC No: ABC1234567',
    'Name: Ravi Kumar',
    'SYNTHETIC TEST - NOT A REAL ID',
])

pdf=OUT/'digilocker-aadhaar-two-pages.pdf'
page=canvas.Canvas(str(pdf),pagesize=(612,792),pageCompression=1)
for title,details in [
    ('DigiLocker document cover',['SYNTHETIC TEST - NOT A REAL ID','Page 1 of 2']),
    ('Unique Identification Authority of India',[
        'DigiLocker Issued Document','Name: Ravi Kumar','Date of Birth: 01/02/1980',
        'Aadhaar No: 1234 5678 9012','SYNTHETIC TEST - NOT A REAL ID','Page 2 of 2']),
]:
    page.setFont('Helvetica-Bold',18);page.drawString(48,700,title)
    page.setFont('Helvetica',15)
    for index,line in enumerate(details):page.drawString(48,640-index*48,line)
    page.showPage()
page.save()
print(f'Created 5 synthetic fixtures in {OUT}')
