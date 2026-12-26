import { Injectable } from '@angular/core';
import { NativeDateAdapter } from '@angular/material/core';

const FRENCH_DATE = /^\s*(?<day>\d{1,2})[/.-](?<month>\d{1,2})[/.-](?<year>\d{4})\s*$/;

/**
 * NativeDateAdapter analyse les dates saisies au clavier avec Date.parse (format américain MM/JJ/AAAA),
 * alors que l'application les affiche en fr-FR (JJ/MM/AAAA) : « 05/01/2027 » devenait le 1er mai et
 * « 30/06/2027 » était refusée. Cet adaptateur lit les saisies au format JJ/MM/AAAA.
 */
@Injectable()
export class FrenchDateAdapter extends NativeDateAdapter {
  override parse(value: unknown, parseFormat?: unknown): Date | null {
    const groups = typeof value === 'string' ? FRENCH_DATE.exec(value)?.groups : undefined;
    if (!groups) {
      return super.parse(value, parseFormat);
    }
    const day = Number(groups['day']);
    const month = Number(groups['month']) - 1;
    const date = new Date(Number(groups['year']), month, day);
    return date.getMonth() === month && date.getDate() === day ? date : this.invalid();
  }
}
