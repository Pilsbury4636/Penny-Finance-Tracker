import { addMonths, today } from '../format.ts'

/**
 * A made-up bank file for demo visitors, who have none at hand. All of last month, so no date is ahead of today.
 * The market and the 320.00 payment are also in the demo's credit card (see DemoService), to show how
 * the import finds duplicates.
 */
export function sampleFile(): string {
  const [year, month] = addMonths(today().slice(0, 7), -1).split('-')
  const rows = [
    ['28', 'CORNER CAFE #12', '-4.25'],
    ['24', 'FRESH MARKET #100', '-71.36'],
    ['22', 'ONLINE PAYMENT THANK YOU', '320.00'],
    ['21', 'CITY CINEMA', '-16.50'],
    ['18', 'CORNER CAFE #12', '-6.10'],
    ['12', 'MAIN STREET BOOKS', '-23.40'],
    ['09', 'ONLINE PAYMENT THANK YOU', '45.00'],
  ]
  return ['Date,Description,Amount', ...rows.map(([day, name, amount]) => `${month}/${day}/${year},${name},${amount}`)].join('\n')
}
