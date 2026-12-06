/**
 * Datos de RingMatch, solo lectura. Se leen de las vistas rm_* que el pipeline crea en la base de
 * RingPass (scripts/vistas-ringmatch.sh) y que apuntan a la base de RingMatch del mismo ambiente.
 * Las entidades son @Immutable: Hibernate nunca escribe en ellas (y MySQL tampoco lo permitiría).
 */
package com.ringpass.ringmatch;
