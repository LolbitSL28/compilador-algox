package com.compi.lenyau2;

import com.compi.lenyau2.semantico.TablaSimbolos;
import com.compi.lenyau2.semantico.TipoDato;
import java.util.*;

public class AssemblyGen {
    private final List<String> polish;
    private final TablaSimbolos tabla;
    private final StringBuilder asm = new StringBuilder();
    private final Stack<String> pila = new Stack<>();
    private final Map<String, TipoDato> tipoTemporales = new HashMap<>();
    private final Map<String, String> literalesString = new HashMap<>();
    private final Map<String, String> constantes = new HashMap<>();
    private int constCount = 0;
    private int stringCount = 0;
    private int tempCount = 0;

    public AssemblyGen(List<String> polish, TablaSimbolos tabla) {
        this.polish = polish;
        this.tabla = tabla;
    }

    // Estructura
    public String generar() {
        recolectarStrings();
        recolectarConstantes();
        escribirEncabezado();
        int posTemporales = asm.length();
        escribirInicioCodigo();

        for (String token : polish) {
            procesarToken(token);
        }

        insertarDeclaracionTemporales(posTemporales);
        escribirFin();
        return asm.toString();
    }

    // Secciones

    private void escribirEncabezado() {
        asm.append(".MODEL SMALL\n.386\n.387\n.STACK 200h\nINCLUDE MACROS.MAC\n\n");
        asm.append(".DATA\n    DATOS_RUNTIME\n");
        for (String var : recolectarVariables()) {
            asm.append("    ").append(var).append(" ").append(directivaDato(tabla.obtener(var))).append("\n");
        }
        for (Map.Entry<String, String> e : literalesString.entrySet()) {
            String literal = e.getKey();
            String nombre = e.getValue();
            String contenido = (literal.startsWith("\"") && literal.endsWith("\"") && literal.length() >= 2)
                    ? literal.substring(1, literal.length() - 1)
                    : literal;
            contenido = contenido.replace("'", "''");
            if (contenido.isEmpty()) {
                asm.append("    ").append(nombre).append(" DB '$'\n");
            } else {
                asm.append("    ").append(nombre).append(" DB '").append(contenido).append("','$'\n");
            }
        }
        for (Map.Entry<String, String> e : constantes.entrySet()) {
            String valor = e.getKey();
            String nombre = e.getValue();
            if (esNumero(valor)) {
                if (valor.contains(".")) {
                    asm.append("    ").append(nombre).append(" REAL4 ").append(valor).append("\n");
                } else {
                    asm.append("    ").append(nombre).append(" DW ").append(valor).append("\n");
                }
            }
        }
    }

    private void escribirInicioCodigo() {
        asm.append("\n.CODE\nINICIO:\n    MOV AX, @DATA\n    MOV DS, AX\n\n");
    }

    private void insertarDeclaracionTemporales(int posicion) {
        StringBuilder decl = new StringBuilder();
        for (Map.Entry<String, TipoDato> e : tipoTemporales.entrySet()) {
            decl.append("    ").append(e.getKey()).append(" ").append(directivaDato(e.getValue())).append("\n");
        }
        asm.insert(posicion, decl.toString());
    }

    private void escribirFin() {
        asm.append("\n    MOV AX, 4C00H\n    INT 21H\nEND INICIO\n");
    }

    private List<String> recolectarVariables() {
        List<String> vars = new ArrayList<>();
        for (String token : polish) {
            if (esIdentificador(token) && !vars.contains(token) && tabla.existe(token)) {
                vars.add(token);
            }
        }
        return vars;
    }

    private void recolectarStrings() {
        for (String token : polish) {
            if (esCadenaLiteral(token) && !literalesString.containsKey(token)) {
                String nombre = "_CAD" + (++stringCount);
                literalesString.put(token, nombre);
            }
        }
    }

    private void recolectarConstantes() {
        for (String token : polish) {
            if (esNumero(token)) {
                if (!constantes.containsKey(token)) {
                    String nombre = "_C" + (++constCount);
                    constantes.put(token, nombre);
                }
            }
        }
    }

    // Tokens
    private void procesarToken(String token) {
        if (token == null || token.isEmpty())
            return;
        else if (esOperadorAritmetico(token))
            procesarAritmetico(token);
        else if (esOperadorRelacional(token))
            procesarRelacional(token);
        else if (esOperadorLogico(token))
            procesarLogico(token);
        else if (token.equals(":="))
            procesarAsignacion();
        else if (token.equals("READ"))
            procesarRead();
        else if (token.equals("WRITE"))
            procesarWrite();
        else if (token.equals("BRF"))
            procesarBRF();
        else if (token.equals("BRI"))
            procesarBRI();
        else if (token.equals("EXIT"))
            asm.append("    MOV AX, 4C00H\n    INT 21H\n");
        else if (esEtiquetaDefinicion(token))
            asm.append(token).append("\n");
        else if (esCadenaLiteral(token))
            pila.push(token);
        else {
            if (esNumero(token) && constantes.containsKey(token)) {
                pila.push(constantes.get(token));
            } else {
                pila.push(token);
            }
        }

    }

    // Operaciones
    private void procesarAritmetico(String op) {
        String der = pila.pop(), izq = pila.pop();
        TipoDato tRes = tipoResultado(tipoDe(izq), tipoDe(der));

        if (op.equals("+") && esConcatenacion(izq, der)) {
            String temp = nuevoTemporal(tRes);
            asm.append("    CONCATENAR ").append(resolverLiteral(izq)).append(", ").append(resolverLiteral(der))
                    .append(", ").append(temp).append("\n");
            pila.push(temp);
            return;
        }

        String izqUse = convertirSiNecesario(izq, tRes);
        String derUse = convertirSiNecesario(der, tRes);
        String temp = nuevoTemporal(tRes);

        String prefijo = (tRes == TipoDato.REAL) ? "R_" : "";
        asm.append("    ").append(prefijo).append(macroAritmetica(op))
                .append(" ").append(izqUse).append(", ").append(derUse).append(", ").append(temp).append("\n");
        pila.push(temp);
    }

    private void procesarRelacional(String op) {
        String der = pila.pop(), izq = pila.pop();
        TipoDato tOperandos = tipoResultado(tipoDe(izq), tipoDe(der));

        String izqUse = convertirSiNecesario(izq, tOperandos);
        String derUse = convertirSiNecesario(der, tOperandos);
        String temp = nuevoTemporal(TipoDato.INT);

        String prefijo = (tOperandos == TipoDato.REAL) ? "R_" : "I_";
        asm.append("    ").append(prefijo).append(macroRelacional(op))
                .append(" ").append(izqUse).append(", ").append(derUse).append(", ").append(temp).append("\n");
        pila.push(temp);
    }

    private void procesarLogico(String op) {
        String temp = nuevoTemporal(TipoDato.INT);

        if (op.equalsIgnoreCase("not")) {
            String operando = pila.pop();
            asm.append("    NOT_L ").append(operando).append(", ").append(temp).append("\n");
        } else {
            String der = pila.pop();
            String izq = pila.pop();
            String macro = op.equalsIgnoreCase("and") ? "AND_L" : "OR_L";
            asm.append("    ").append(macro).append(" ").append(izq).append(", ").append(der).append(", ").append(temp)
                    .append("\n");
        }

        pila.push(temp);
    }

    private void procesarAsignacion() {
        String expresion = pila.pop();
        String variable = pila.pop();
        TipoDato tVar = tabla.obtener(variable);
        if (tVar == TipoDato.REAL && tipoDe(expresion) == TipoDato.INT) {
            expresion = convertirAReal(expresion);
        } else {
            expresion = resolverLiteral(expresion);
        }

        String macro = (tVar == TipoDato.REAL) ? "R_ASIGNAR" : (tVar == TipoDato.STRING) ? "S_ASIGNAR" : "I_ASIGNAR";
        asm.append("    ").append(macro).append(" ").append(variable).append(", ").append(expresion).append("\n");
    }

    private void procesarRead() {
        String var = pila.pop();
        TipoDato t = tabla.obtener(var);
        String macro = (t == TipoDato.REAL) ? "READ_R" : (t == TipoDato.STRING) ? "READ_S" : "READ_I";
        asm.append("    ").append(macro).append(" ").append(var).append("\n");
    }

    private void procesarWrite() {
        if (pila.isEmpty()) {
            throw new IllegalStateException("Pila vacía en WRITE. ASM generado:\n" + asm);
        }
        String val = pila.pop();
        TipoDato t = tipoDe(val);
        String macro = (t == TipoDato.REAL) ? "WRITE_R" : (t == TipoDato.STRING) ? "WRITE" : "WRITE_I";
        String valFinal = resolverLiteral(val);
        asm.append("    ").append(macro).append(" ").append(valFinal).append("\n");
    }

    private void procesarBRF() {
        String etiqueta = pila.pop();
        String cond = pila.pop();
        asm.append("    JF ").append(cond).append(", ").append(etiqueta).append("\n");
    }

    private void procesarBRI() {
        asm.append("    JMP ").append(pila.pop()).append("\n");
    }

    // Conversiones
    private String convertirSiNecesario(String operando, TipoDato tipoObjetivo) {
        if (tipoObjetivo != TipoDato.REAL || tipoDe(operando) != TipoDato.INT)
            return operando;
        return convertirAReal(operando);
    }

    private String convertirAReal(String operando) {
        String tConv = nuevoTemporal(TipoDato.REAL);
        asm.append("    I2R ").append(operando).append(", ").append(tConv).append("\n");
        return tConv;
    }

    // Extra
    private String nuevoTemporal(TipoDato tipo) {
        String t = "_T" + (++tempCount);
        tipoTemporales.put(t, tipo);
        return t;
    }

    private TipoDato tipoResultado(TipoDato a, TipoDato b) {
        return (a == TipoDato.REAL || b == TipoDato.REAL) ? TipoDato.REAL : TipoDato.INT;
    }

    private boolean esConcatenacion(String izq, String der) {
        return tipoDe(izq) == TipoDato.STRING && tipoDe(der) == TipoDato.STRING;
    }

    private String resolverLiteral(String token) {
        return esCadenaLiteral(token) ? literalesString.get(token) : token;
    }

    private TipoDato tipoDe(String token) {
        if (tipoTemporales.containsKey(token))
            return tipoTemporales.get(token);
        if (tabla.existe(token))
            return tabla.obtener(token);
        for (Map.Entry<String, String> e : constantes.entrySet()) {
            if (e.getValue().equals(token)) {
                return e.getKey().contains(".") ? TipoDato.REAL : TipoDato.INT;
            }
        }
        if (esNumero(token))
            return token.contains(".") ? TipoDato.REAL : TipoDato.INT;
        if (esCadenaLiteral(token))
            return TipoDato.STRING;
        return TipoDato.INT;
    }

    private String directivaDato(TipoDato t) {
        if (t == TipoDato.REAL)
            return "REAL4 0.0";
        if (t == TipoDato.STRING)
            return "DB 81 DUP('$')";
        return "DW 0";
    }

    private boolean esNumero(String t) {
        try {
            Double.parseDouble(t);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean esTokenControl(String t) {
        return esNumero(t) || esOperadorAritmetico(t) || esOperadorRelacional(t) || esOperadorLogico(t)
                || t.equals(":=") || t.equals("BRF") || t.equals("BRI")
                || t.equals("READ") || t.equals("WRITE") || t.equals("EXIT")
                || esEtiquetaDefinicion(t) || esEtiquetaSalto(t);
    }

    private boolean esCadenaLiteral(String t) {
        if (t == null || t.isEmpty())
            return false;
        if (t.startsWith("\"") && t.endsWith("\"") && t.length() >= 2)
            return true;
        return !esTokenControl(t)
                && !tabla.existe(t)
                && !tipoTemporales.containsKey(t)
                && !constantes.containsValue(t)
                && !literalesString.containsValue(t);
    }

    private boolean esEtiquetaDefinicion(String t) {
        return t.matches("_L\\d+:");
    }

    private boolean esEtiquetaSalto(String t) {
        return t.matches("_L\\d+");
    }

    // Funciones para no llenar arriba con ifs y else ifs
    private boolean esOperadorAritmetico(String t) {
        return t.equals("+") || t.equals("-") || t.equals("*") || t.equals("/");
    }

    private boolean esOperadorRelacional(String t) {
        return t.equals(">") || t.equals("<") || t.equals(">=") || t.equals("<=") || t.equals("=") || t.equals("<>");
    }

    private boolean esOperadorLogico(String t) {
        return t.equalsIgnoreCase("and") || t.equalsIgnoreCase("or") || t.equalsIgnoreCase("not");
    }

    private String macroAritmetica(String op) {
        switch (op) {
            case "+":
                return "SUMAR";
            case "-":
                return "RESTA";
            case "*":
                return "MULTI";
            case "/":
                return "DIVIDE";
            default:
                return "";
        }
    }

    private String macroRelacional(String op) {
        switch (op) {
            case ">":
                return "MAYOR";
            case "<":
                return "MENOR";
            case ">=":
                return "MAYORIGUAL";
            case "<=":
                return "MENORIGUAL";
            case "=":
                return "IGUAL";
            case "<>":
                return "DIFERENTES";
            default:
                return "";
        }
    }

    private boolean esIdentificador(String t) {
        return !esTokenControl(t) && !esCadenaLiteral(t);
    }
}