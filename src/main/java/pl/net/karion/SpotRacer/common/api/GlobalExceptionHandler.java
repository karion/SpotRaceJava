package pl.net.karion.SpotRacer.common.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import pl.net.karion.SpotRacer.assignment.exception.AssignmentNotFoundException;
import pl.net.karion.SpotRacer.assignment.exception.AssignmentStartDateCannotBeMovedBackException;
import pl.net.karion.SpotRacer.assignment.exception.SpotAlreadyAssignedException;
import pl.net.karion.SpotRacer.company.exception.CompanyHaveActiveElements;
import pl.net.karion.SpotRacer.company.exception.CompanyNameCollision;
import pl.net.karion.SpotRacer.company.exception.CompanyNotFound;
import pl.net.karion.SpotRacer.reservation.exception.*;
import pl.net.karion.SpotRacer.spot.exception.LocationNotFoundException;
import pl.net.karion.SpotRacer.spot.exception.SpotNotFoundException;
import pl.net.karion.SpotRacer.user.exception.*;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleIllegalArgument(IllegalArgumentException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(UserNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse handleUserNotFound(UserNotFoundException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(LocationNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse handleUserNotFound(LocationNotFoundException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(UserMustHaveRoleException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleUserMustHaveRole(UserMustHaveRoleException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(UserEmailTakenException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse handleUserEmailTaken(UserEmailTakenException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(SpotNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse handleSpotNotFound(SpotNotFoundException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(SpotAlreadyAssignedException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse handleSpotAlreadyAssigned(SpotAlreadyAssignedException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(AssignmentNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse handleAssignmentNotFound(AssignmentNotFoundException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(AssignmentStartDateCannotBeMovedBackException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse handleAssignmentNotFound(AssignmentStartDateCannotBeMovedBackException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(ReservationRequiresSelfOrAdminException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ErrorResponse handleReservationRequiresSelfOrAdminException(ReservationRequiresSelfOrAdminException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(ReservationAlreadyTakenException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse handleReservationAlreadyTakenException(ReservationAlreadyTakenException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(ReservationNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse handleReservationNotFoundException(ReservationNotFoundException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(ReservationTooFarInFutureException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleReservationTooFarInFutureException(ReservationTooFarInFutureException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(ReservationWithAssignmentNotReleasedYetException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse handleReservationWithAssignmentNotReleasedYetException(ReservationWithAssignmentNotReleasedYetException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(CompanyNameCollision.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse handleCompanyNameCollision(CompanyNameCollision ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(CompanyNotFound.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse handleCompanyNotFound(CompanyNotFound ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(CompanyHaveActiveElements.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse handleCompanyHaveActiveElements(CompanyHaveActiveElements ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(CantSetCompanyAdminWithoutCompanyException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse handleCompanyHaveActiveElements(CantSetCompanyAdminWithoutCompanyException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(CantChangeCompanyException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleCompanyHaveActiveElements(CantChangeCompanyException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(CantSetOtherCompanyThenOwnException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ErrorResponse handleCompanyHaveActiveElements(CantSetOtherCompanyThenOwnException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(CantChangeUserFromOtherCompanyException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ErrorResponse handleCompanyHaveActiveElements(CantChangeUserFromOtherCompanyException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(OnlyAdminCanSetAdminException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ErrorResponse handleCompanyHaveActiveElements(OnlyAdminCanSetAdminException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity handleResponseStatusException(ResponseStatusException ex) {
        return new ResponseEntity(new ErrorResponse(ex.getReason()), ex.getStatusCode());
    }

    @ExceptionHandler(CompanyAdminHasNoCompanyException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ErrorResponse handleCompanyAdminHasNoCompany(CompanyAdminHasNoCompanyException ex) {
        return new ErrorResponse(ex.getMessage());
    }
}
