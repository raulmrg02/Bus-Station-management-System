package com.example.busstationmanagementsystem.config;

import com.example.busstationmanagementsystem.controller.BusController;
import com.example.busstationmanagementsystem.controller.BusStationController;
import com.example.busstationmanagementsystem.controller.BusTripController;
import com.example.busstationmanagementsystem.controller.DutyAssignmentController;
import com.example.busstationmanagementsystem.controller.PassengerController;
import com.example.busstationmanagementsystem.controller.RouteController;
import com.example.busstationmanagementsystem.controller.StaffController;
import com.example.busstationmanagementsystem.controller.TicketController;
import org.hibernate.LazyInitializationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;

import java.util.NoSuchElementException;

/**
 * Shows templates/error.html instead of the Whitelabel page or a stack trace for everything the
 * controllers do not handle themselves
 * (for example opening or deleting a record that does not exist).
 * Validation and business-rule errors on forms are not handled here: they are shown on the form itself.
 */
@ControllerAdvice(assignableTypes = {
        BusController.class,
        BusStationController.class,
        BusTripController.class,
        DutyAssignmentController.class,
        PassengerController.class,
        RouteController.class,
        StaffController.class,
        TicketController.class
})
public class ErrorPageExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ErrorPageExceptionHandler.class);

    @ExceptionHandler(NoSuchElementException.class)
    public ModelAndView handleNotFound(NoSuchElementException exception) {
        return page(HttpStatus.NOT_FOUND, exception.getMessage(),
                "The requested record could not be found. Check its ID and try again.");
    }

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    public ModelAndView handleRuleViolation(RuntimeException exception) {
        return page(HttpStatus.BAD_REQUEST, exception.getMessage(),
                "The request conflicts with the application's validation or business rules.");
    }

    @ExceptionHandler(LazyInitializationException.class)
    public ModelAndView handleLazyInitialization(LazyInitializationException exception) {
        log.error("Related database data was accessed after its session closed", exception);
        return page(HttpStatus.INTERNAL_SERVER_ERROR,
                "The application could not load related data needed to complete this operation.",
                "A database relationship was accessed after its Hibernate session had closed. The operation was not completed; the technical details are recorded in the server log.");
    }

    @ExceptionHandler(DataAccessException.class)
    public ModelAndView handleDatabaseError(DataAccessException exception) {
        log.warn("Database operation failed", exception);
        return page(HttpStatus.CONFLICT,
                "The database could not complete this operation.",
                "A related record or database constraint may prevent this change. Check whether other records still depend on it.");
    }

    @ExceptionHandler(Exception.class)
    public ModelAndView handleOther(Exception exception) {
        if (exception instanceof ErrorResponse errorResponse) {
            HttpStatus status = HttpStatus.resolve(errorResponse.getStatusCode().value());
            return page(status != null ? status : HttpStatus.BAD_REQUEST,
                    "The request could not be processed.",
                    "Review the request and try again.");
        }
        log.error("Unexpected error", exception);
        return page(HttpStatus.INTERNAL_SERVER_ERROR,
                "The server encountered an unexpected error.",
                "The operation could not be completed. Technical details are recorded in the server log.");
    }

    private ModelAndView page(HttpStatus status, String message, String meaning) {
        ModelAndView view = new ModelAndView("error");
        view.setStatus(status);
        view.addObject("status", status.value());
        view.addObject("error", status.getReasonPhrase());
        view.addObject("message", message);
        view.addObject("meaning", meaning);
        return view;
    }
}