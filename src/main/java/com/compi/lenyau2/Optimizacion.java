package com.compi.lenyau2;

import java.util.ArrayList;
import java.util.List;

public class Optimizacion {

    public static List<String> optimizar(List<String> polishOriginal) {
        List<String> actual = new ArrayList<>(polishOriginal);
        boolean cambio = true;

        while (cambio) {
            cambio = false;
            List<String> optimizado = new ArrayList<>();

            for (int i = 0; i < actual.size(); i++) {
                if (i + 2 < actual.size()) {
                    String a = actual.get(i);
                    String b = actual.get(i + 1);
                    String op = actual.get(i + 2);

                    if (esNumero(a) && esNumero(b) && esOperadorAritmetico(op)) {
                        String resultado = evaluar(a, b, op);
                        optimizado.add(resultado);
                        i += 2;
                        cambio = true;
                        continue;
                    }
                }
                optimizado.add(actual.get(i));
            }
            actual = optimizado;
        }

        return actual;
    }

    private static boolean esOperadorAritmetico(String t) {
        return t.equals("+") || t.equals("-") || t.equals("*") || t.equals("/");
    }

    private static boolean esNumero(String t) {
        try {
            Double.parseDouble(t);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static String evaluar(String izq, String der, String op) {
        double vIzq = Double.parseDouble(izq);
        double vDer = Double.parseDouble(der);
        double res = 0;
        switch (op) {
            case "+":
                res = vIzq + vDer;
                break;
            case "-":
                res = vIzq - vDer;
                break;
            case "*":
                res = vIzq * vDer;
                break;
            case "/":
                res = vIzq / vDer;
                break;
        }
        if (res == (long) res)
            return String.valueOf((long) res);
        return String.valueOf(res);
    }
}