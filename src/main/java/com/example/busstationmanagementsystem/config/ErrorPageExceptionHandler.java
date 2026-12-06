package com.example.busstationmanagementsystem.config;

import com.example.busstationmanagementsystem.controller.BusController;
import com.example.busstationmanagementsystem.controller.BusStationController;
import com.example.busstationmanagementsystem.controller.BusTripController;
import com.example.busstationmanagementsystem.controller.DutyAssignmentController;
import com.example.busstationmanagementsystem.controller.StaffController;
import com.example.busstationmanagementsystem.controller.TicketController;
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
 * controllers of buses, bus stations, bus trips, duty assignments, staff and tickets do not handle themselves
 * (for example opening or deleting a record that does not exist).
 * Validation and business-rule errors on forms are not handled here: they are shown on the form itself.
 */
@ControllerAdvice(assignableTypes = {
        BusController.class,
        BusStationController.class,
        BusTripController.class,
        DutyAssignmentController.class,
        StaffController.class,
        TicketController.class
})
public class ErrorPageExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ErrorPageExceptionHandler.class);

    @ExceptionHandler(NoSuchElementException.class)
    public ModelAndView handleNotFound(NoSuchElementException exception) {
        return page(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    public ModelAndView handleRuleViolation(RuntimeException exception) {
        return page(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(DataAccessException.class)
    public ModelAndView handleDatabaseError(DataAccessException exception) {
        log.warn("Database operation failed", exception);
        return page(HttpStatus.CONFLICT,
                "The database could not complete this operation. Related data may still depend on this record.");
    }

    @ExceptionHandler(Exception.class)
    public ModelAndView handleOther(Exception exception) {
        if (exception instanceof ErrorResponse errorResponse) {
            HttpStatus status = HttpStatus.resolve(errorResponse.getStatusCode().value());
            return page(status != null ? status : HttpStatus.BAD_REQUEST, "The request could not be processed.");
        }
        log.error("Unexpected error", exception);
        return page(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong. Please try again.");
    }

    private ModelAndView page(HttpStatus status, String message) {
        ModelAndView view = new ModelAndView("error");
        view.setStatus(status);
        view.addObject("status", status.value());
        view.addObject("error", status.getReasonPhrase());
        view.addObject("message", message);
        return view;
    }
}