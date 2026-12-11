.MODEL SMALL
.386
.387
.STACK 200h
INCLUDE MACROS.MAC

.DATA
    DATOS_RUNTIME
    limite REAL4 0.0
    encontrado DW 0
    n DW 0
    fact REAL4 0.0
    i DW 0
    contador DW 0
    prueba DW 0
    _CAD1 DB 'Buscando el primer factorial mayor a:','$'
    _CAD2 DB 'Factorial de ','$'
    _CAD3 DB ' es ','$'
    _CAD5 DB '>>> Coincide exactamente con el limite <<<','$'
    _CAD11 DB 'La prueba logica se cumple.','$'
    _CAD6 DB 'Busqueda terminada con exito.','$'
    _CAD4 DB '>>> Este es el primero que supera el limite <<<','$'
    _CAD8 DB 'Contando: ','$'
    _CAD9 DB '  (a la mitad del conteo)','$'
    _CAD10 DB 'Despegue!','$'
    _CAD7 DB 'Ningun factorial supero el limite en el rango dado.','$'
    _C2 DW 0
    _C3 DW 1
    _C6 DW 3
    _C5 DW 5
    _C1 REAL4 500.0
    _C7 DW 7
    _C4 DW 10
    _T6 DW 0
    _T5 REAL4 0.0
    _T8 DW 0
    _T7 DW 0
    _T9 DW 0
    _T18 DW 0
    _T19 DW 0
    _T14 DW 0
    _T15 DW 0
    _T16 DW 0
    _T17 DW 0
    _T10 DW 0
    _T21 DW 0
    _T11 DW 0
    _T12 DW 0
    _T13 DW 0
    _T2 REAL4 0.0
    _T1 DW 0
    _T4 REAL4 0.0
    _T3 DW 0
    _T20 DW 0

.CODE
INICIO:
    MOV AX, @DATA
    MOV DS, AX

    R_ASIGNAR limite, _C1
    I_ASIGNAR encontrado, _C2
    READ_R limite
    WRITE _CAD1
    WRITE_R limite
    I_ASIGNAR n, _C3
_L1:
    I_MENORIGUAL n, _C4, _T1
    JF _T1, _L2
    I2R _C3, _T2
    R_ASIGNAR fact, _T2
    I_ASIGNAR i, _C3
_L3:
    I_MENORIGUAL i, n, _T3
    JF _T3, _L4
    I2R i, _T4
    R_MULTI fact, _T4, _T5
    R_ASIGNAR fact, _T5
    SUMAR i, _C3, _T6
    I_ASIGNAR i, _T6
    JMP _L3
_L4:
    WRITE _CAD2
    WRITE_I n
    WRITE _CAD3
    WRITE_R fact
    R_MAYOR fact, limite, _T7
    I_IGUAL encontrado, _C2, _T8
    AND_L _T7, _T8, _T9
    JF _T9, _L5
    WRITE _CAD4
    I_ASIGNAR encontrado, _C3
    MOV AX, 4C00H
    INT 21H
    JMP _L6
_L5:
    R_IGUAL fact, limite, _T10
    JF _T10, _L7
    WRITE _CAD5
_L7:
_L6:
    SUMAR n, _C3, _T11
    I_ASIGNAR n, _T11
    JMP _L1
_L2:
    I_IGUAL encontrado, _C3, _T12
    JF _T12, _L9
    WRITE _CAD6
    JMP _L10
_L9:
    WRITE _CAD7
_L10:
    I_ASIGNAR contador, _C5
_L11:
    WRITE _CAD8
    WRITE_I contador
    I_IGUAL contador, _C6, _T13
    JF _T13, _L12
    WRITE _CAD9
_L12:
    RESTA contador, _C3, _T14
    I_ASIGNAR contador, _T14
    I_MENORIGUAL contador, _C2, _T15
    JF _T15, _L11
    WRITE _CAD10
    I_ASIGNAR prueba, _C7
    I_MAYOR prueba, _C2, _T16
    I_MENOR prueba, _C4, _T17
    AND_L _T16, _T17, _T18
    I_IGUAL prueba, _C5, _T19
    NOT_L _T19, _T20
    OR_L _T18, _T20, _T21
    JF _T21, _L14
    WRITE _CAD11
_L14:

    MOV AX, 4C00H
    INT 21H
END INICIO
