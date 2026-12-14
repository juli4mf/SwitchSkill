package switchskillbackend.exception;

import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler({
            UsuarioInvalidoException.class,
            HabilidadeInvalidaException.class,
            SolicitacaoInvalidaException.class,
            TrocaInvalidaException.class,
            AvaliacaoInvalidaException.class,
            MensagemInvalidaException.class,
            NotificacaoInvalidaException.class,
            IllegalArgumentException.class,
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class
    })
    public ResponseEntity<Map<String, String>> handleBusinessException(Exception ex) {
        String msg = ex.getMessage();
        if (ex instanceof HttpMessageNotReadableException) {
            msg = "Formato de dados inválido na requisição.";
        } else if (ex instanceof MethodArgumentTypeMismatchException || ex instanceof MissingServletRequestParameterException) {
            msg = "Parâmetro inválido ou ausente na requisição.";
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("erro", msg != null && !msg.isBlank() ? msg : "Requisição inválida."));
    }

    @ExceptionHandler(SecurityException.class)
    public ResponseEntity<Map<String, String>> handleForbidden(SecurityException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("erro", ex.getMessage() != null ? ex.getMessage() : "Acesso negado."));
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<Map<String, String>> handleDatabase(DataAccessException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("erro", "Operação recusada pelas regras de integridade do banco de dados."));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleGeneric(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("erro", "Erro interno ao processar sua solicitação."));
    }
}
