package com.compi.lenyau2;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

import com.compi.lenyau2.ast.Programa;
import com.compi.lenyau2.semantico.Resolver;

import java.nio.file.Path;
import java.util.List;

public class Main {
    public static void main(String[] args) {

        String file = "ejemplo.algox";
        Path path = Paths.get(file);

        try {
            // Lexer
            String contenido = Files.readString(path);

            Lexer lexer = new Lexer(contenido);
            TokenList listaTokens = lexer.analizeToken();
            System.out.println("--ANALISIS LEXICO--");
            System.out.println("Tokens generados:");
            TokenList current = listaTokens;
            while (current != null) {
                Token token = current.getToken();
                System.out.println(
                        "Token: " + token.getTypeTokenNumber() + ", Tipo: " + token.getType() + ", Valor: "
                                + token.getValue() + ", Línea: " + token.getLine());
                current = current.getNext();
            }
            // Parser
            System.out.println("\n--ANALISIS SINTACTICO--");
            Parser parser = new Parser(listaTokens);
            Programa prog = parser.parse();

            if (!parser.getErrores().isEmpty()) {
                System.out.println("Se encontraron " + parser.getErrores().size() + " error(es) sintáctico(s):");
                for (String e : parser.getErrores()) {
                    System.out.println("  " + e);
                }
                return;
            }

            System.out.println("\nAnálisis sintáctico exitoso. Sentencias principales: " + prog.sentencias.size());

            // Resolver (Analisis semantico)
            System.out.println("\n--ANALISIS SEMANTICO--");
            Resolver resolver = new Resolver();
            prog.accept(resolver);
            List<String> erroresSemanticos = resolver.getErrores();

            if (!erroresSemanticos.isEmpty()) {
                System.out.println("Se encontraron " + erroresSemanticos.size() + " error(es) semántico(s):");
                for (String e : erroresSemanticos) {
                    System.out.println("  " + e);
                }
                return;

            } else {
                System.out.println("Análisis semántico exitoso. El programa es válido.");

                // Polish
                System.out.println("\n--POLISH--");

                PolishVisitor polish = new PolishVisitor();
                prog.accept(polish);
                for (String p : polish.getPolish()) {
                    System.out.print(p + " | ");
                }

                System.out.println("\n--OPTIMIZACION--");
                List<String> optimizado = Optimizacion.optimizar(polish.getPolish());
                for (String p : optimizado) {
                    System.out.print(p + " | ");
                }
                System.out.println();

                // Assembly
                System.out.println("\n--ENSAMBLADOR--");
                AssemblyGen gen = new AssemblyGen(optimizado, resolver.getTabla());
                String assembly = gen.generar();
                System.out.println(assembly);
                Files.writeString(Paths.get("output.asm"), assembly);
                ensamblarYEnlazar("output");
            }

        } catch (IOException e) {
            System.out.println("Error al leer el archivo: " + e.getMessage());
        }
    }

    private static void ensamblarYEnlazar(String baseName) {
        try {
            File dirProyecto = new File(".");

            String rutaUasm = "C:\\UASM\\uasm64.exe";
            String rutaJwlink = "C:\\UASM\\JWlink.exe";

            ProcessBuilder pbUasm = new ProcessBuilder(rutaUasm, "-mz", baseName + ".asm");
            pbUasm.directory(dirProyecto);
            pbUasm.inheritIO();
            int exitUasm = pbUasm.start().waitFor();

            if (exitUasm != 0) {
                System.out.println("Error al ensamblar con UASM (código: " + exitUasm + ")");
                return;
            }

            ProcessBuilder pbLink = new ProcessBuilder(rutaJwlink, "format", "dos", "file", baseName + ".obj");
            pbLink.directory(dirProyecto);
            pbLink.inheritIO();
            int exitLink = pbLink.start().waitFor();

            if (exitLink != 0) {
                System.out.println("Error al enlazar con JWlink (código: " + exitLink + ")");
                return;
            }

            System.out.println("Compilación exitosa: se generaron " + baseName + ".obj y " + baseName + ".exe");

        } catch (IOException | InterruptedException e) {
            System.out.println("Error ejecutando UASM/JWlink: " + e.getMessage());
        }
    }

}
