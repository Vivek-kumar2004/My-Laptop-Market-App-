import io
import unittest
import zipfile

from products_write import _parse_xlsx


def _xlsx_bytes() -> bytes:
    workbook = """<?xml version="1.0" encoding="UTF-8"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
 xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Laptops" sheetId="1" r:id="rId1"/>
    <sheet name="Chargers" sheetId="2" r:id="rId2"/>
  </sheets>
</workbook>
"""
    rels = """<?xml version="1.0" encoding="UTF-8"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
</Relationships>
"""
    sheet1 = """<?xml version="1.0" encoding="UTF-8"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <sheetData>
    <row r="1"><c r="A1" t="inlineStr"><is><t>Model</t></is></c><c r="B1" t="inlineStr"><is><t>Qty</t></is></c></row>
    <row r="2"><c r="A2" t="inlineStr"><is><t>T480</t></is></c><c r="B2"><v>12</v></c></row>
  </sheetData>
</worksheet>
"""
    sheet2 = """<?xml version="1.0" encoding="UTF-8"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <sheetData>
    <row r="1"><c r="A1" t="inlineStr"><is><t>Part</t></is></c><c r="B1" t="inlineStr"><is><t>Watts</t></is></c></row>
    <row r="2"><c r="A2" t="inlineStr"><is><t>USB-C</t></is></c><c r="B2"><v>65</v></c></row>
  </sheetData>
</worksheet>
"""
    buffer = io.BytesIO()
    with zipfile.ZipFile(buffer, "w") as archive:
        archive.writestr("xl/workbook.xml", workbook)
        archive.writestr("xl/_rels/workbook.xml.rels", rels)
        archive.writestr("xl/worksheets/sheet1.xml", sheet1)
        archive.writestr("xl/worksheets/sheet2.xml", sheet2)
    return buffer.getvalue()


class StockSheetParseTests(unittest.TestCase):
    def test_reads_every_worksheet_and_keeps_first_sheet_for_old_apps(self):
        parsed = _parse_xlsx(_xlsx_bytes())
        self.assertEqual(parsed["headers"], ["Model", "Qty"])
        self.assertEqual(parsed["rows"], [["T480", "12"]])
        self.assertEqual([sheet["name"] for sheet in parsed["sheets"]], ["Laptops", "Chargers"])
        self.assertEqual(parsed["sheets"][1]["headers"], ["Part", "Watts"])
        self.assertEqual(parsed["sheets"][1]["rows"], [["USB-C", "65"]])


if __name__ == "__main__":
    unittest.main()
