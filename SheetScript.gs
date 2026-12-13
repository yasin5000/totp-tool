// Google Sheet > Extensions > Apps Script. Paste, then Deploy as Web app.
function doPost(e) {
  var lock = LockService.getScriptLock();
  lock.waitLock(15000);
  try {
    var column = Number(e.parameter.column);
    var value = e.parameter.value;
    if (!(column >= 1 && column <= 10) || !value) return ContentService.createTextOutput('ERROR');
    var sheet = SpreadsheetApp.getActiveSpreadsheet().getSheets()[0];
    // first empty cell below the last filled cell of this column
    var values = sheet.getRange(1, column, sheet.getMaxRows(), 1).getValues();
    var row = values.length;
    while (row > 0 && values[row - 1][0] === '') row--;
    row++;
    if (row > sheet.getMaxRows()) sheet.insertRowAfter(sheet.getMaxRows());
    var cell = sheet.getRange(row, column);
    cell.setNumberFormat('@').setValue(value.charAt(0) === '=' ? "'" + value : value);
    SpreadsheetApp.flush();
    return ContentService.createTextOutput('OK ' + cell.getA1Notation());
  } finally {
    lock.releaseLock();
  }
}
