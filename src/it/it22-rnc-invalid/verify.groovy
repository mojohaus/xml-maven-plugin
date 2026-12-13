def log = new File(basedir, 'build.log').text
assert log.contains('doc1.xml, line 18,')
assert log.contains('error: element "doc1" incomplete; missing required element "valid"')
