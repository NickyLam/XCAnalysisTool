package com.xinchuang.analyzer.code.visitor;

import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.visitor.VoidVisitorAdapter;
import com.xinchuang.analyzer.code.model.CodeIssue;

import java.util.ArrayList;
import java.util.List;

public class OracleApiVisitor extends VoidVisitorAdapter<Void> {

    private final List<CodeIssue> issues = new ArrayList<>();
    private final String filePath;

    public OracleApiVisitor(String filePath) {
        this.filePath = filePath;
    }

    @Override
    public void visit(MethodCallExpr expr, Void arg) {
        super.visit(expr, arg);

        if (isOracleApi(expr)) {
            issues.add(CodeIssue.builder()
                .filePath(filePath)
                .lineNumber(expr.getBegin().map(p -> p.line).orElse(0))
                .issueType("ORACLE_API")
                .originalCode(expr.toString())
                .suggestion("使用标准 JDBC API 替换")
                .severity("HIGH")
                .build());
        }
    }

    @Override
    public void visit(VariableDeclarator var, Void arg) {
        super.visit(var, arg);

        String type = var.getType().asString();
        if (type.contains("oracle") || type.contains("Oracle")) {
            issues.add(CodeIssue.builder()
                .filePath(filePath)
                .lineNumber(var.getBegin().map(p -> p.line).orElse(0))
                .issueType("ORACLE_TYPE")
                .originalCode(var.getType().asString())
                .suggestion("使用标准 JDBC 类型替换")
                .severity("HIGH")
                .build());
        }
    }

    private boolean isOracleApi(MethodCallExpr expr) {
        String qualifiedName = expr.getScope()
            .map(s -> s.toString())
            .orElse("") + "." + expr.getNameAsString();

        return qualifiedName.toLowerCase().contains("oracle");
    }

    public List<CodeIssue> getIssues() {
        return issues;
    }
}
