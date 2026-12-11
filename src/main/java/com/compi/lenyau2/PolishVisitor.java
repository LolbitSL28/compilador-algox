package com.compi.lenyau2;

import com.compi.lenyau2.ast.*;
import java.util.ArrayList;
import java.util.List;

public class PolishVisitor implements Visitor<Void> {
    private final List<String> polish = new ArrayList<>();
    private int labelCount = 0;

    public List<String> getPolish() {
        return polish;
    }

    private String nuevaEtiqueta() {
        return "_L" + (++labelCount);
    }

    @Override
    public Void visitLiteral(Literal l) {
        polish.add(l.valor);
        return null;
    }

    @Override
    public Void visitIdentificador(Identificador i) {
        polish.add(i.nombre);
        return null;
    }

    @Override
    public Void visitBinary(Binary b) {
        b.izq.accept(this);
        b.der.accept(this);
        polish.add(b.op);
        return null;
    }

    @Override
    public Void visitUnary(Unary u) {
        u.expr.accept(this);
        polish.add(u.op);
        return null;
    }

    @Override
    public Void visitAsignacion(Asignacion a) {
        polish.add(a.id);
        a.expresion.accept(this);
        polish.add(":=");
        return null;
    }

    @Override
    public Void visitLeer(Leer l) {
        polish.add(l.id);
        polish.add("READ");
        return null;
    }

    @Override
    public Void visitEscribir(Escribir e) {
        e.expresion.accept(this);
        polish.add("WRITE");
        return null;
    }

    @Override
    public Void visitSalir(Salir s) {
        polish.add("EXIT");
        return null;
    }

    @Override
    public Void visitSi(Si s) {
        String lFalso = nuevaEtiqueta();
        String lFin = nuevaEtiqueta();

        s.condicion.accept(this);
        polish.add(lFalso);
        polish.add("BRF");
        s.entonces.accept(this);

        if (s.sino != null) {
            polish.add(lFin);
            polish.add("BRI");
            polish.add(lFalso + ":");
            s.sino.accept(this);
            polish.add(lFin + ":");
        } else {
            polish.add(lFalso + ":");
        }
        return null;
    }

    @Override
    public Void visitMientras(Mientras m) {
        String lInicio = nuevaEtiqueta();
        String lFin = nuevaEtiqueta();

        polish.add(lInicio + ":");
        m.condicion.accept(this);
        polish.add(lFin);
        polish.add("BRF");
        m.cuerpo.accept(this);
        polish.add(lInicio);
        polish.add("BRI");
        polish.add(lFin + ":");
        return null;
    }

    @Override
    public Void visitRepetir(Repetir r) {
        String lInicio = nuevaEtiqueta();

        polish.add(lInicio + ":");
        r.cuerpo.accept(this);
        r.condicion.accept(this);
        polish.add(lInicio);
        polish.add("BRF");
        return null;
    }

    @Override
    public Void visitDesde(Desde d) {
        String lInicio = nuevaEtiqueta();
        String lFin = nuevaEtiqueta();

        polish.add(d.id);
        d.inicio.accept(this);
        polish.add(":=");
        polish.add(lInicio + ":");
        polish.add(d.id);
        d.fin.accept(this);
        polish.add("<=");
        polish.add(lFin);
        polish.add("BRF");
        d.cuerpo.accept(this);
        polish.add(d.id);
        polish.add(d.id);
        if (d.paso != null) {
            d.paso.accept(this);
        } else {
            polish.add("1");
        }
        polish.add("+");
        polish.add(":=");
        polish.add(d.id);
        polish.add(lInicio);
        polish.add("BRI");
        polish.add(lFin + ":");
        return null;
    }

    @Override
    public Void visitPrograma(Programa p) {
        for (NodoAST s : p.sentencias)
            s.accept(this);
        return null;
    }

    @Override
    public Void visitBloque(Bloque b) {
        for (NodoAST s : b.sentencias)
            s.accept(this);
        return null;
    }

    @Override
    public Void visitDeclaracion(Declaracion d) {
        return null;
    }
}