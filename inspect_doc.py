from docx import Document
d=Document('target/aspose-formal-final/aspose-sample.docx')
for p in d.paragraphs:
 t=p.text.strip()
 if t:
  lvl=p._p.pPr.outlineLvl.val if p._p.pPr is not None and p._p.pPr.outlineLvl is not None else '-'
  print(repr(t),p.style.name,lvl)
